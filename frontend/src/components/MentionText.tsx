import { useNavigate } from 'react-router-dom';

const TOKEN_PATTERN = /https?:\/\/[^\s<>]+|(^|[^A-Za-z0-9._])@([A-Za-z0-9._]{3,24})(?![A-Za-z0-9._])/gi;

export default function MentionText({ text }: { text: string }) {
    const navigate = useNavigate();
    const parts: React.ReactNode[] = [];
    let lastIndex = 0;
    let match: RegExpExecArray | null;
    const tokenPattern = new RegExp(TOKEN_PATTERN.source, TOKEN_PATTERN.flags);
    while ((match = tokenPattern.exec(text)) !== null) {
        const isLink = match[0].startsWith('http://') || match[0].startsWith('https://');
        const start = match.index + (isLink ? 0 : match[1].length);
        parts.push(text.slice(lastIndex, start));
        if (isLink) {
            const rawUrl = match[0];
            const url = rawUrl.replace(/[),.!?;:]+$/, '');
            const trailing = rawUrl.slice(url.length);
            parts.push(<a key={`${start}-${url}`} href={url} target="_blank" rel="noreferrer noopener" onClick={(event) => event.stopPropagation()} className="text-sky-400 hover:text-sky-300 hover:underline">{url}</a>);
            parts.push(trailing);
            lastIndex = match.index + rawUrl.length;
            continue;
        }
        const username = match[2];
        parts.push(<button key={`${start}-${username}`} type="button" onClick={(event) => { event.stopPropagation(); navigate(`/u/${encodeURIComponent(username)}`); }} onKeyDown={(event) => event.stopPropagation()} className="inline cursor-pointer border-0 bg-transparent p-0 font-semibold text-sky-400 hover:text-sky-300 hover:underline">@{username}</button>);
        lastIndex = tokenPattern.lastIndex;
    }
    parts.push(text.slice(lastIndex));
    return <>{parts}</>;
}
