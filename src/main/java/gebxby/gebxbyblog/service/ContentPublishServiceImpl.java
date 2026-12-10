package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentImageRequest;
import gebxby.gebxbyblog.dto.ContentRequest;
import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.model.Content;
import gebxby.gebxbyblog.model.User;
import gebxby.gebxbyblog.model.VoteDirection;
import gebxby.gebxbyblog.repository.ContentRepository;
import gebxby.gebxbyblog.repository.ContentVoteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ContentPublishServiceImpl implements ContentPublishService {
    private static final Logger log = LoggerFactory.getLogger(ContentPublishServiceImpl.class);
    private static final String PUBLISHED = "PUBLISHED";
    private static final String DRAFT = "DRAFT";

    private final ContentRepository contentRepository;
    private final ContentVoteRepository voteRepository;
    private final UserService userService;
    private final ArticleContentPolicy articlePolicy;
    private final UserSnapshotService userSnapshotService;
    private final ForumMapper mapper;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public ContentPublishServiceImpl(ContentRepository contentRepository, ContentVoteRepository voteRepository,
                                     UserService userService, ArticleContentPolicy articlePolicy,
                                     UserSnapshotService userSnapshotService, ForumMapper mapper,
                                     ActivityLogService activityLogService, NotificationService notificationService) {
        this.contentRepository = contentRepository;
        this.voteRepository = voteRepository;
        this.userService = userService;
        this.articlePolicy = articlePolicy;
        this.userSnapshotService = userSnapshotService;
        this.mapper = mapper;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    @Override
    public ContentResponse publish(ContentRequest request, User author) {
        userService.ensureActive(author);
        return publishActiveUserRequest(request, author);
    }

    private ContentResponse publishActiveUserRequest(ContentRequest request, User author) {
        Content content = new Content();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        content.setIdContent(UUID.randomUUID());
        articlePolicy.applyPublishedFields(content, request);
        content.setStatus(PUBLISHED);
        content.setUser(userSnapshotService.snapshot(author));
        content.setCreatedAt(now);
        content.setUpdatedAt(now);
        Content saved = contentRepository.save(content);
        recordPublicationSafely(saved, author);
        notifyPublishedSafely(saved, author);
        notifyMentionsSafely(saved, author);
        return mapper.toContentResponse(saved, VoteDirection.NONE, true);
    }

    @Override
    public ContentResponse saveDraft(UUID draftId, ContentRequest request, User author) {
        userService.ensureActive(author);
        Content draft = draftId == null ? new Content() : getContentOrThrow(draftId);
        if (draftId == null) {
            draft.setIdContent(UUID.randomUUID());
            draft.setUser(userSnapshotService.snapshot(author));
            draft.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        } else {
            requireOwnerOrAdmin(draft, author);
            if (!isDraft(draft)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tulisan ini sudah diterbitkan");
            refreshAuthorSnapshot(draft, author);
        }
        articlePolicy.applyDraftFields(draft, request);
        draft.setStatus(DRAFT);
        draft.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        Content saved = contentRepository.save(draft);
        return mapper.toContentResponse(saved, resolveUserVote(saved.getIdContent(), author), true);
    }

    @Override
    public ContentResponse publishDraft(UUID draftId, ContentRequest request, User author) {
        userService.ensureActive(author);
        Content draft = getContentOrThrow(draftId);
        requireOwnerOrAdmin(draft, author);
        if (!isDraft(draft)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tulisan ini bukan draft");
        refreshAuthorSnapshot(draft, author);
        articlePolicy.applyPublishedFields(draft, request);
        LocalDateTime publishedAt = LocalDateTime.now(ZoneOffset.UTC);
        draft.setStatus(PUBLISHED);
        draft.setCreatedAt(publishedAt);
        draft.setUpdatedAt(publishedAt);
        Content saved = contentRepository.save(draft);
        recordPublicationSafely(saved, author);
        notifyMentionsSafely(saved, author);
        return mapper.toContentResponse(saved, resolveUserVote(saved.getIdContent(), author), true);
    }

    @Override
    public ContentResponse publishDocx(MultipartFile file, String category, String title,
                                       List<ContentImageRequest> images, User author) throws IOException {
        userService.ensureActive(author);
        String text = articlePolicy.extractDocxText(file);
        return publishActiveUserRequest(new ContentRequest(title, null, text, category,
                images == null ? List.of() : images), author);
    }

    private Content getContentOrThrow(UUID id) {
        return contentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tulisan tidak ditemukan"));
    }

    private void requireOwnerOrAdmin(Content content, User actor) {
        if (userService.isAdmin(actor)) return;
        UUID ownerId = content.getUser() == null ? null : content.getUser().getUserID();
        if (ownerId == null || !ownerId.equals(actor.getUserID())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Hanya pemilik atau admin yang boleh mengubah data ini");
        }
    }

    private boolean isDraft(Content content) { return content != null && DRAFT.equalsIgnoreCase(content.getStatus()); }

    private VoteDirection resolveUserVote(UUID contentId, User viewer) {
        if (viewer == null || viewer.getUserID() == null) return VoteDirection.NONE;
        return voteRepository.findByContentIdAndUserId(contentId, viewer.getUserID())
                .map(vote -> vote.getVote()).orElse(VoteDirection.NONE);
    }

    private void refreshAuthorSnapshot(Content content, User actor) {
        UUID ownerId = content.getUser() == null ? null : content.getUser().getUserID();
        content.setUser(ownerId != null && actor != null && ownerId.equals(actor.getUserID())
                ? userSnapshotService.snapshot(actor) : userSnapshotService.snapshot(content.getUser()));
    }

    private void recordPublicationSafely(Content content, User author) {
        try { activityLogService.recordPublication(content, author); }
        catch (RuntimeException ex) { log.warn("Publication log failed for content {}. Content save remains successful.", content.getIdContent(), ex); }
    }

    private void notifyPublishedSafely(Content content, User author) {
        if (notificationService == null) return;
        try { notificationService.notifyContentPublished(content, author); }
        catch (RuntimeException ex) { log.warn("Follower notifications failed for content {}", content.getIdContent(), ex); }
    }

    private void notifyMentionsSafely(Content content, User author) {
        if (notificationService == null) return;
        try { notificationService.notifyContentMentions(content, author); }
        catch (RuntimeException ex) { log.warn("Mention notifications failed for content {}", content.getIdContent(), ex); }
    }

}
