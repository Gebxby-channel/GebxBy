package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentRequest;
import gebxby.gebxbyblog.dto.ContentRepostRequest;
import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.model.Content;
import gebxby.gebxbyblog.model.ContentRepostReference;
import gebxby.gebxbyblog.model.User;
import gebxby.gebxbyblog.model.VoteDirection;
import gebxby.gebxbyblog.repository.ContentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ContentRepostServiceImpl implements ContentRepostService {
    private static final Logger log = LoggerFactory.getLogger(ContentRepostServiceImpl.class);
    private final ContentRepository contentRepository;
    private final UserService userService;
    private final ArticleContentPolicy articlePolicy;
    private final UserSnapshotService userSnapshotService;
    private final ForumMapper mapper;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public ContentRepostServiceImpl(ContentRepository contentRepository, UserService userService,
                                    ArticleContentPolicy articlePolicy, UserSnapshotService userSnapshotService,
                                    ForumMapper mapper, ActivityLogService activityLogService,
                                    NotificationService notificationService) {
        this.contentRepository = contentRepository;
        this.userService = userService;
        this.articlePolicy = articlePolicy;
        this.userSnapshotService = userSnapshotService;
        this.mapper = mapper;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    @Override
    public ContentResponse repost(UUID contentId, ContentRepostRequest request, User author) {
        userService.ensureActive(author);
        Content original = getContentOrThrow(contentId);
        if (!isPublished(original)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tulisan tidak ditemukan");
        String type = request == null || request.type() == null ? "REPOST" : request.type().trim().toUpperCase(Locale.ROOT);
        if (!"REPOST".equals(type) && !"QUOTE".equals(type)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jenis repost tidak valid");
        String quoteText = request == null || request.text() == null ? "" : request.text().trim();
        if (quoteText.length() > 2_000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kutipan maksimal 2.000 karakter");
        if ("QUOTE".equals(type) && quoteText.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Isi komentar quote wajib diisi");

        ContentRepostReference reference = original.getRepostReference();
        if (reference == null) {
            reference = new ContentRepostReference();
            reference.setIdContent(original.getIdContent());
            reference.setHead(original.getHead());
            reference.setPreview(org.jsoup.Jsoup.parse(original.getParagrafs() == null ? "" : original.getParagrafs()).text());
            reference.setKategori(original.getKategori());
            reference.setCreatedAt(original.getCreatedAt());
            reference.setUser(userSnapshotService.snapshot(original.getUser()));
            if (reference.getPreview().length() > 360) reference.setPreview(reference.getPreview().substring(0, 360));
        }

        String body = "QUOTE".equals(type)
                ? "<p>" + HtmlUtils.htmlEscape(quoteText).replace("\n", "<br>") + "</p>"
                : "<p>Repost</p>";
        Content repost = new Content();
        repost.setIdContent(UUID.randomUUID());
        articlePolicy.applyPublishedFields(repost, new ContentRequest(original.getHead(), null, body, original.getKategori(), List.of()));
        repost.setUser(userSnapshotService.snapshot(author));
        repost.setStatus("PUBLISHED");
        repost.setRepostType(type);
        repost.setRepostReference(reference);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        repost.setCreatedAt(now);
        repost.setUpdatedAt(now);
        Content saved = contentRepository.save(repost);
        try { activityLogService.recordPublication(saved, author); }
        catch (RuntimeException ex) { log.warn("Repost activity log failed for content {}", saved.getIdContent(), ex); }
        notifyPublishedSafely(saved, author);
        if ("QUOTE".equals(type)) notifyMentionsSafely(saved, author);
        return mapper.toContentResponse(saved, VoteDirection.NONE, false);
    }

    private Content getContentOrThrow(UUID id) {
        return contentRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tulisan tidak ditemukan"));
    }

    private boolean isPublished(Content content) {
        return content == null || content.getStatus() == null || "PUBLISHED".equalsIgnoreCase(content.getStatus());
    }

    private void notifyPublishedSafely(Content content, User author) {
        if (notificationService == null) return;
        try { notificationService.notifyContentPublished(content, author); }
        catch (RuntimeException ex) { log.warn("Repost follower notifications failed for content {}", content.getIdContent(), ex); }
    }

    private void notifyMentionsSafely(Content content, User author) {
        if (notificationService == null) return;
        try { notificationService.notifyContentMentions(content, author); }
        catch (RuntimeException ex) { log.warn("Repost mention notifications failed for content {}", content.getIdContent(), ex); }
    }

}
