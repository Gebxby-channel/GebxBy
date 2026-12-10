package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.dto.ContentStatsResponse;
import gebxby.gebxbyblog.dto.VoteBatchResponse;
import gebxby.gebxbyblog.model.Content;
import gebxby.gebxbyblog.model.ContentVote;
import gebxby.gebxbyblog.model.User;
import gebxby.gebxbyblog.model.VoteDirection;
import gebxby.gebxbyblog.repository.CommentRepository;
import gebxby.gebxbyblog.repository.ContentRepository;
import gebxby.gebxbyblog.repository.ContentVoteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class ContentVoteServiceImpl implements ContentVoteService {
    private static final Logger log = LoggerFactory.getLogger(ContentVoteServiceImpl.class);
    private final ContentRepository contentRepository;
    private final ContentVoteRepository voteRepository;
    private final CommentRepository commentRepository;
    private final UserService userService;
    private final ContentCounterService counterService;
    private final NotificationService notificationService;
    private final ContentAnalyticsService analyticsService;
    private final ForumMapper mapper;

    public ContentVoteServiceImpl(ContentRepository contentRepository, ContentVoteRepository voteRepository,
                                  CommentRepository commentRepository, UserService userService,
                                  ContentCounterService counterService, NotificationService notificationService,
                                  ContentAnalyticsService analyticsService, ForumMapper mapper) {
        this.contentRepository = contentRepository;
        this.voteRepository = voteRepository;
        this.commentRepository = commentRepository;
        this.userService = userService;
        this.counterService = counterService;
        this.notificationService = notificationService;
        this.analyticsService = analyticsService;
        this.mapper = mapper;
    }

    @Override
    public ContentStatsResponse vote(UUID id, VoteDirection vote, User voter) {
        userService.ensureActive(voter);
        VoteDirection requestedVote = vote == null ? VoteDirection.NONE : vote;
        Content content = getContentOrThrow(id);
        if (!isPublished(content)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Draft belum bisa divote");
        Optional<ContentVote> existing = voteRepository.findByContentIdAndUserId(id, voter.getUserID());
        boolean newUpvote = requestedVote == VoteDirection.UP
                && existing.map(current -> current.getVote() != VoteDirection.UP).orElse(true);
        int upDelta = 0;
        int downDelta = 0;

        if (existing.isPresent()) {
            ContentVote current = existing.get();
            if (requestedVote == VoteDirection.NONE || current.getVote() == requestedVote) {
                if (current.getVote() == VoteDirection.UP) upDelta--;
                else if (current.getVote() == VoteDirection.DOWN) downDelta--;
                voteRepository.delete(current);
                requestedVote = VoteDirection.NONE;
            } else {
                if (current.getVote() == VoteDirection.UP) upDelta--;
                else if (current.getVote() == VoteDirection.DOWN) downDelta--;
                if (requestedVote == VoteDirection.UP) upDelta++;
                else if (requestedVote == VoteDirection.DOWN) downDelta++;
                current.setVote(requestedVote);
                current.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
                current.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
                voteRepository.save(current);
            }
        } else if (requestedVote != VoteDirection.NONE) {
            ContentVote newVote = new ContentVote();
            newVote.setId(ContentVote.buildId(id, voter.getUserID()));
            newVote.setContentId(id);
            newVote.setUserId(voter.getUserID());
            newVote.setVote(requestedVote);
            newVote.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
            newVote.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
            voteRepository.save(newVote);
            if (requestedVote == VoteDirection.UP) upDelta++;
            else if (requestedVote == VoteDirection.DOWN) downDelta++;
        }

        if (upDelta != 0 || downDelta != 0) {
            Content updated = counterService.incrementVotes(id, upDelta, downDelta);
            if (updated != null) content = updated;
        }
        if (newUpvote) notifyUpvoteSafely(content, voter);
        analyticsService.invalidate();
        return mapper.toStatsResponse(content, commentRepository.countByContentIdAndDeletedFalse(id), requestedVote);
    }

    @Override
    public VoteBatchResponse batchVotes(Collection<UUID> contentIds, User viewer) {
        if (contentIds == null || contentIds.isEmpty()) return new VoteBatchResponse(List.of());
        List<UUID> ids = contentIds.stream().filter(java.util.Objects::nonNull).distinct().limit(100).toList();
        Map<UUID, VoteDirection> votesByContent = new HashMap<>();
        if (viewer != null && viewer.getUserID() != null) {
            voteRepository.findByContentIdInAndUserId(ids, viewer.getUserID())
                    .forEach(vote -> votesByContent.put(vote.getContentId(), vote.getVote()));
        }
        Map<UUID, Content> contentsById = new HashMap<>();
        contentRepository.findAllById(ids).forEach(content -> contentsById.put(content.getIdContent(), content));
        List<ContentStatsResponse> stats = ids.stream().map(contentsById::get)
                .filter(java.util.Objects::nonNull)
                .filter(content -> isPublished(content) || canViewDraft(content, viewer))
                .map(content -> mapper.toStatsResponse(content,
                        commentRepository.countByContentIdAndDeletedFalse(content.getIdContent()),
                        votesByContent.getOrDefault(content.getIdContent(), VoteDirection.NONE)))
                .toList();
        return new VoteBatchResponse(stats);
    }

    @Override
    public List<ContentResponse> findVotedByUser(User viewer, VoteDirection direction) {
        if (viewer == null || viewer.getUserID() == null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login diperlukan untuk melihat vote tersimpan");
        if (direction != VoteDirection.UP && direction != VoteDirection.DOWN)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Arah vote harus UP atau DOWN");
        List<UUID> contentIds = voteRepository.findByUserId(viewer.getUserID()).stream()
                .filter(vote -> vote.getVote() == direction)
                .sorted((left, right) -> {
                    if (left.getCreatedAt() == null) return 1;
                    if (right.getCreatedAt() == null) return -1;
                    return right.getCreatedAt().compareTo(left.getCreatedAt());
                })
                .map(ContentVote::getContentId).distinct().toList();
        Map<UUID, Content> contentById = new HashMap<>();
        contentRepository.findAllById(contentIds).stream().filter(this::isPublished)
                .forEach(content -> contentById.put(content.getIdContent(), content));
        return contentIds.stream().map(contentById::get).filter(java.util.Objects::nonNull)
                .map(content -> mapper.toContentResponse(content, direction)).toList();
    }

    private Content getContentOrThrow(UUID id) {
        return contentRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tulisan tidak ditemukan"));
    }

    private boolean isPublished(Content content) {
        return content == null || content.getStatus() == null || "PUBLISHED".equalsIgnoreCase(content.getStatus());
    }

    private boolean canViewDraft(Content content, User viewer) {
        if (content == null || content.getStatus() == null || !"DRAFT".equalsIgnoreCase(content.getStatus())
                || viewer == null || viewer.getUserID() == null) return false;
        if (userService.isAdmin(viewer)) return true;
        UUID ownerId = content.getUser() == null ? null : content.getUser().getUserID();
        return ownerId != null && ownerId.equals(viewer.getUserID());
    }

    private void notifyUpvoteSafely(Content content, User voter) {
        if (notificationService == null) return;
        try { notificationService.notifyContentUpvote(content, voter); }
        catch (RuntimeException ex) { log.warn("Upvote notification could not be created for content {}", content.getIdContent(), ex); }
    }
}
