import DOMPurify from 'dompurify';

export function sanitizeArticle(html?: string) {
  return DOMPurify.sanitize(html ?? '', {
    USE_PROFILES: { html: true },
    ADD_ATTR: ['target', 'rel'],
  });
}

export function linkifyMentions(html?: string) {
  const documentValue = new DOMParser().parseFromString(sanitizeArticle(html), 'text/html');
  const walker = documentValue.createTreeWalker(documentValue.body, NodeFilter.SHOW_TEXT);
  const textNodes: Text[] = [];
  while (walker.nextNode()) {
    const node = walker.currentNode as Text;
    if (node.parentElement?.closest('a, code, pre, script, style')) continue;
    if (/@[A-Za-z0-9._]{3,24}|https?:\/\//i.test(node.data)) textNodes.push(node);
  }
  for (const node of textNodes) {
    const text = node.data;
    const fragment = documentValue.createDocumentFragment();
    let lastIndex = 0;
    const tokenPattern = /https?:\/\/[^\s<>]+|(^|[^A-Za-z0-9._])@([A-Za-z0-9._]{3,24})(?![A-Za-z0-9._])/gi;
    let match: RegExpExecArray | null;
    while ((match = tokenPattern.exec(text)) !== null) {
      const isUrl = /^https?:\/\//i.test(match[0]);
      if (isUrl) {
        const rawUrl = match[0];
        const url = rawUrl.replace(/[),.!?;:]+$/, '');
        if (!url) continue;
        fragment.append(text.slice(lastIndex, match.index));
        const link = documentValue.createElement('a');
        link.href = url;
        link.target = '_blank';
        link.rel = 'noopener noreferrer';
        link.className = 'font-semibold text-sky-400 hover:text-sky-300 hover:underline';
        link.textContent = url;
        fragment.append(link, rawUrl.slice(url.length));
        lastIndex = match.index + rawUrl.length;
        continue;
      }
      const mentionStart = match.index + match[1].length;
      fragment.append(text.slice(lastIndex, mentionStart));
      const username = match[2];
      const link = documentValue.createElement('a');
      link.href = `/u/${encodeURIComponent(username)}`;
      link.className = 'font-semibold text-sky-400 hover:text-sky-300 hover:underline';
      link.textContent = `@${username}`;
      fragment.append(link);
      lastIndex = tokenPattern.lastIndex;
    }
    if (lastIndex === 0) continue;
    fragment.append(text.slice(lastIndex));
    node.replaceWith(fragment);
  }
  return documentValue.body.innerHTML;
}

export function stripHtml(html?: string) {
  const element = document.createElement('div');
  element.innerHTML = sanitizeArticle(html);
  return element.textContent?.trim() ?? '';
}
