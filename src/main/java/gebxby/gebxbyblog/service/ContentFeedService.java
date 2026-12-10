package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.dto.ContentSummaryResponse;
import gebxby.gebxbyblog.dto.FeedResponse;
import gebxby.gebxbyblog.model.Comment;
import gebxby.gebxbyblog.model.Content;
import gebxby.gebxbyblog.model.ContentVote;
import gebxby.gebxbyblog.model.User;
import gebxby.gebxbyblog.model.VoteDirection;
import gebxby.gebxbyblog.repository.CommentRepository;
import gebxby.gebxbyblog.repository.ContentRepository;
import gebxby.gebxbyblog.repository.ContentVoteRepository;
import gebxby.gebxbyblog.repository.FollowRepository;
import gebxby.gebxbyblog.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Arrays;
import java.util.regex.Pattern;

@Service
public class ContentFeedService implements ContentFeedOperations {
    private static final int DEFAULT_FEED_LIMIT = 20;
    private static final int MAX_FEED_LIMIT = 50;

    private final ContentRepository contentRepository;
    private final ContentVoteRepository voteRepository;
    private final CommentRepository commentRepository;
    private final ForumMapper mapper;
    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    @Autowired
    public ContentFeedService(ContentRepository contentRepository,
                              ContentVoteRepository voteRepository,
                              CommentRepository commentRepository,
                              FollowRepository followRepository,
                              ForumMapper mapper,
                              UserRepository userRepository,
                              UserService userService) {
        this.contentRepository = contentRepository;
        this.voteRepository = voteRepository;
        this.commentRepository = commentRepository;
        this.mapper = mapper;
        this.followRepository = followRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    public ContentFeedService(ContentRepository contentRepository,
                              ContentVoteRepository voteRepository,
                              CommentRepository commentRepository,
                              FollowRepository followRepository,
                              ForumMapper mapper) {
        this(contentRepository, voteRepository, commentRepository, followRepository, mapper, null, null);
    }

    public ContentFeedService(ContentRepository contentRepository,
                              ContentVoteRepository voteRepository,
                              CommentRepository commentRepository,
                              ForumMapper mapper) {
        this(contentRepository, voteRepository, commentRepository, null, mapper, null, null);
    }

    @Override
    public List<ContentResponse> findAll(User viewer) {
        List<Content> contents = contentRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(this::isPublished).toList();
        Map<UUID, VoteDirection> votes = resolveUserVotes(contents, viewer);
        return contents.stream().map(content -> mapper.toContentResponse(content,
                votes.getOrDefault(content.getIdContent(), VoteDirection.NONE))).toList();
    }

    @Override
    public List<ContentResponse> findByCategory(String category, User viewer) {
        if (!StringUtils.hasText(category) || "all".equalsIgnoreCase(category)) return findAll(viewer);
        List<Content> contents = contentRepository.findByKategoriIgnoreCaseOrderByCreatedAtDesc(category.trim()).stream()
                .filter(this::isPublished).toList();
        Map<UUID, VoteDirection> votes = resolveUserVotes(contents, viewer);
        return contents.stream().map(content -> mapper.toContentResponse(content,
                votes.getOrDefault(content.getIdContent(), VoteDirection.NONE))).toList();
    }

    @Override
    public List<ContentResponse> findByAuthor(UUID authorId, User viewer) {
        List<Content> contents = contentRepository.findByAuthorIdOrderByCreatedAtDesc(authorId).stream()
                .filter(content -> isPublished(content) || canViewDraft(content, viewer)).toList();
        Map<UUID, VoteDirection> votes = resolveUserVotes(contents, viewer);
        return contents.stream().map(content -> mapper.toContentResponse(content,
                votes.getOrDefault(content.getIdContent(), VoteDirection.NONE))).toList();
    }

    @Override
    public Page<ContentResponse> getPagedContent(int page, int size, String sortBy, String category, User viewer) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, sortBy != null ? sortBy : "createdAt"));
        Page<Content> contentPage = category != null && !category.isEmpty()
                && !category.equalsIgnoreCase("All") && !category.equalsIgnoreCase("General")
                ? contentRepository.findByKategori(category, pageable)
                : contentRepository.findAll(pageable);
        return contentPage.map(content -> mapper.toContentResponse(content,
                resolveUserVotes(List.of(content), viewer).getOrDefault(content.getIdContent(), VoteDirection.NONE)));
    }

    public List<ContentResponse> feed(String mode, String category, int limit, User viewer) {
        String feedMode = normalizeFeedMode(mode);
        int pageSize = clampFeedLimit(limit);
        List<Content> contents = switch (feedMode) {
            case "category" -> feedByCategory(category, 0, pageSize);
            case "trending" -> trendingFeed(0, pageSize);
            case "recommended" -> recommendedFeed(viewer, 0, pageSize);
            case "following" -> followingFeed(viewer, 0, pageSize);
            default -> contentRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, pageSize));
        };
        List<Content> visibleContents = contents.stream()
                .filter(this::isPublished)
                .limit(pageSize)
                .toList();
        hydrateAuthorPhotos(visibleContents);
        Map<UUID, VoteDirection> votes = resolveUserVotes(visibleContents, viewer);
        return visibleContents.stream()
                .map(content -> mapper.toContentResponse(content, votes.getOrDefault(content.getIdContent(), VoteDirection.NONE)))
                .toList();
    }

    public FeedResponse feedPage(String mode, String category, int page, int limit, User viewer) {
        return feedPage(mode, category, page, limit, "newest", viewer);
    }

    public FeedResponse feedPage(String mode, String category, int page, int limit, String sort, User viewer) {
        String feedMode = normalizeFeedMode(mode);
        int pageSize = clampFeedLimit(limit);
        int pageNumber = Math.max(0, page);
        String requestedSort = normalizeSort(sort);
        List<Content> contents = requestedSort.equals("newest")
                ? switch (feedMode) {
                    case "category" -> feedPageByCategory(category, pageNumber, pageSize + 1);
                    case "trending" -> trendingFeedPage(pageNumber, pageSize + 1);
                    case "recommended" -> recommendedFeedPage(viewer, pageNumber, pageSize + 1);
                    case "following" -> followingFeedPage(viewer, pageNumber, pageSize + 1);
                    default -> contentRepository.findFeedPageBy(PageRequest.of(pageNumber, pageSize + 1));
                }
                : sortedFeedPage(feedMode, category, pageNumber, pageSize + 1, viewer, requestedSort);
        boolean hasMore = contents.size() > pageSize;
        List<Content> pageContents = contents.stream()
                .filter(this::isPublished)
                .limit(pageSize)
                .toList();
        hydrateAuthorPhotos(pageContents);
        Map<UUID, VoteDirection> votes = resolveUserVotes(pageContents, viewer);
        List<ContentSummaryResponse> items = pageContents.stream()
                .map(content -> mapper.toContentSummaryResponse(content, votes.getOrDefault(content.getIdContent(), VoteDirection.NONE)))
                .toList();
        return new FeedResponse(items, pageNumber, pageSize, hasMore);
    }

    public FeedResponse profileFeedPage(UUID authorId, int page, int limit, User viewer) {
        return profileFeedPage(authorId, page, limit, "newest", viewer);
    }

    public FeedResponse profileFeedPage(UUID authorId, int page, int limit, String sort, User viewer) {
        return profileFeedPage(authorId, page, limit, sort, false, viewer);
    }

    public FeedResponse profileFeedPage(UUID authorId, int page, int limit, String sort, boolean includeDrafts, User viewer) {
        int pageSize = Math.max(1, Math.min(limit <= 0 ? 3 : limit, 20));
        int pageNumber = Math.max(0, page);
        boolean canSeeDrafts = includeDrafts && viewer != null && (viewer.isAdmin() || authorId.equals(viewer.getUserID()));
        boolean oldestFirst = "oldest".equalsIgnoreCase(sort);
        Pageable pageable = PageRequest.of(pageNumber, pageSize + 1);
        List<Content> contents = canSeeDrafts
                ? oldestFirst
                    ? contentRepository.findProfileFeedOldestByAuthorId(authorId, pageable)
                    : contentRepository.findProfileFeedByAuthorId(authorId, pageable)
                : oldestFirst
                    ? contentRepository.findPublishedProfileFeedOldestByAuthorId(authorId, pageable)
                    : contentRepository.findPublishedProfileFeedByAuthorId(authorId, pageable);
        boolean hasMore = contents.size() > pageSize;
        List<Content> pageContents = contents.stream()
                .limit(pageSize)
                .toList();
        hydrateAuthorPhotos(pageContents);
        Map<UUID, VoteDirection> votes = resolveUserVotes(pageContents, viewer);
        List<ContentSummaryResponse> items = pageContents.stream()
                .map(content -> mapper.toContentSummaryResponse(content, votes.getOrDefault(content.getIdContent(), VoteDirection.NONE)))
                .toList();
        return new FeedResponse(items, pageNumber, pageSize, hasMore);
    }

    private List<Content> feedPageByCategory(String category, int page, int limit) {
        if (!StringUtils.hasText(category) || "all".equalsIgnoreCase(category)) {
            return contentRepository.findFeedPageBy(PageRequest.of(page, limit));
        }
        String normalized = normalizeCategory(category);
        String categoryPattern = "Utas".equals(normalized)
                ? "^(Utas|QNA|QA)$"
                : "^" + Pattern.quote(normalized) + "$";
        return contentRepository.findFeedPageByCategory(categoryPattern, PageRequest.of(page, limit));
    }

    private List<Content> sortedFeedPage(String mode, String category, int page, int limit, User viewer, String sort) {
        PageRequest request = PageRequest.of(page, limit);
        if (mode.equals("category")) {
            String normalized = normalizeCategory(category);
            String pattern = "Utas".equals(normalized) ? "^(Utas|QNA|QA)$" : "^" + Pattern.quote(normalized) + "$";
            return sort.equals("oldest")
                    ? contentRepository.findPublishedCategoryOldest(pattern, request)
                    : contentRepository.findPublishedCategoryPopular(pattern, request);
        }
        if (mode.equals("following")) {
            Set<UUID> followedIds = new HashSet<>(viewer == null || viewer.getFollowingUserIds() == null
                    ? Set.of() : viewer.getFollowingUserIds());
            if (viewer != null && followRepository != null && viewer.getUserID() != null) {
                followRepository.findByFollowerUserId(viewer.getUserID()).stream()
                        .map(follow -> follow.getTargetUserId()).filter(Objects::nonNull).forEach(followedIds::add);
            }
            if (followedIds.isEmpty()) return List.of();
            return sort.equals("oldest")
                    ? contentRepository.findFollowingFeedOldest(followedIds, List.of(), request)
                    : contentRepository.findFollowingFeedPopular(followedIds, List.of(), request);
        }
        return sort.equals("oldest")
                ? contentRepository.findPublishedFeedOldest(request)
                : contentRepository.findPublishedFeedPopular(request);
    }

    private List<Content> trendingFeedPage(int page, int limit) {
        LocalDateTime recentWindow = LocalDateTime.now(ZoneOffset.UTC).minusDays(14);
        List<Content> recent = contentRepository.findFeedPageByCreatedAtAfterOrderByUpCountDescCreatedAtDesc(
                recentWindow,
                PageRequest.of(page, limit)
        );
        if (recent.isEmpty()) {
            recent = contentRepository.findPublishedFeedPopular(PageRequest.of(page, limit));
        }
        return recent;
    }

    private List<Content> recommendedFeedPage(User viewer, int page, int limit) {
        if (viewer == null || viewer.getUserID() == null) {
            return trendingFeedPage(page, limit);
        }
        RecommendationProfile profile = buildRecommendationProfile(viewer);
        if (profile.isEmpty()) {
            return trendingFeedPage(page, limit);
        }
        Set<UUID> authors = profile.preferredAuthors();
        Set<String> categories = profile.categoryWeights().entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        if (authors.isEmpty() && categories.isEmpty()) return trendingFeedPage(page, limit);
        return contentRepository.findFollowingFeedPage(authors, categories, PageRequest.of(page, limit)).stream()
                .sorted(Comparator.comparingDouble((Content content) -> recommendationScore(content, profile)).reversed())
                .toList();
    }

    private List<Content> followingFeedPage(User viewer, int page, int limit) {
        if (viewer == null || viewer.getUserID() == null) {
            return List.of();
        }
        Set<UUID> followedIds = new HashSet<>(viewer.getFollowingUserIds() == null ? Set.of() : viewer.getFollowingUserIds());
        if (followRepository != null) {
            followRepository.findByFollowerUserId(viewer.getUserID()).stream()
                    .map(follow -> follow.getTargetUserId())
                    .filter(Objects::nonNull)
                    .forEach(followedIds::add);
        }
        if (followedIds.isEmpty()) {
            return List.of();
        }
        return contentRepository.findFollowingFeedPage(followedIds, List.of(), PageRequest.of(page, limit)).stream()
                .filter(this::isPublished)
                .toList();
    }

    private List<Content> feedByCategory(String category, int page, int limit) {
        if (!StringUtils.hasText(category) || "all".equalsIgnoreCase(category)) {
            return contentRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, limit));
        }
        String normalized = normalizeCategory(category);
        if ("Utas".equals(normalized)) {
            return contentRepository.findFeedPageByCategory("^(Utas|QNA|QA)$", PageRequest.of(page, limit));
        }
        return contentRepository.findByKategoriIgnoreCaseOrderByCreatedAtDesc(normalized, PageRequest.of(page, limit));
    }

    private List<Content> trendingFeed(int page, int limit) {
        return trendingFeedPage(page, limit);
    }

    private List<Content> recommendedFeed(User viewer, int page, int limit) {
        return recommendedFeedPage(viewer, page, limit);
    }

    private List<Content> followingFeed(User viewer, int page, int limit) {
        if (viewer == null || viewer.getUserID() == null) {
            return List.of();
        }
        Set<UUID> followedIds = new HashSet<>(viewer.getFollowingUserIds() == null ? Set.of() : viewer.getFollowingUserIds());
        if (followRepository != null) {
            followRepository.findByFollowerUserId(viewer.getUserID()).stream()
                    .map(follow -> follow.getTargetUserId())
                    .filter(Objects::nonNull)
                    .forEach(followedIds::add);
        }
        if (followedIds.isEmpty()) {
            return List.of();
        }
        return contentRepository.findFollowingFeed(followedIds, List.of(), PageRequest.of(page, limit)).stream()
                .filter(this::isPublished)
                .toList();
    }

    private RecommendationProfile buildRecommendationProfile(User viewer) {
        Map<String, Integer> categoryWeights = new HashMap<>();
        Set<UUID> preferredAuthors = new HashSet<>(viewer.getFollowingUserIds() == null ? Set.of() : viewer.getFollowingUserIds());
        Set<UUID> interactedContentIds = new HashSet<>();

        List<ContentVote> votes = voteRepository.findByUserId(viewer.getUserID());
        Map<UUID, ContentVote> votesByContent = votes.stream()
                .collect(Collectors.toMap(ContentVote::getContentId, Function.identity(), (first, second) -> first));
        interactedContentIds.addAll(votesByContent.keySet());

        Set<UUID> contentIds = new HashSet<>(votesByContent.keySet());
        commentRepository.findByAuthorId(viewer.getUserID()).stream()
                .map(Comment::getContentId)
                .filter(Objects::nonNull)
                .forEach(id -> {
                    contentIds.add(id);
                    interactedContentIds.add(id);
                });

        Map<UUID, Content> interactedContents = contentRepository.findAllById(contentIds).stream()
                .collect(Collectors.toMap(Content::getIdContent, Function.identity(), (first, second) -> first));

        interactedContents.forEach((contentId, content) -> {
            ContentVote vote = votesByContent.get(contentId);
            int weight = vote == null
                    ? 1
                    : vote.getVote() == VoteDirection.UP ? 3
                    : vote.getVote() == VoteDirection.DOWN ? -2
                    : 0;
            if (StringUtils.hasText(content.getKategori()) && weight != 0) {
                categoryWeights.merge(normalizeCategory(content.getKategori()), weight, Integer::sum);
            }
            if (weight > 0 && content.getUser() != null && content.getUser().getUserID() != null) {
                preferredAuthors.add(content.getUser().getUserID());
            }
        });

        contentRepository.findByAuthorIdOrderByCreatedAtDesc(viewer.getUserID()).stream()
                .filter(this::isPublished)
                .limit(8)
                .map(Content::getKategori)
                .filter(StringUtils::hasText)
                .map(this::normalizeCategory)
                .forEach(category -> categoryWeights.merge(category, 1, Integer::sum));

        return new RecommendationProfile(categoryWeights, preferredAuthors, interactedContentIds);
    }

    private double recommendationScore(Content content, RecommendationProfile profile) {
        double score = trendingScore(content);
        String category = normalizeCategory(content.getKategori());
        score += profile.categoryWeights().getOrDefault(category, 0) * 14.0;
        UUID authorId = content.getUser() == null ? null : content.getUser().getUserID();
        if (authorId != null && profile.preferredAuthors().contains(authorId)) {
            score += 18.0;
        }
        if (profile.interactedContentIds().contains(content.getIdContent())) {
            score -= 60.0;
        }
        return score;
    }

    private double trendingScore(Content content) {
        LocalDateTime createdAt = content.getCreatedAt() == null ? LocalDateTime.now(ZoneOffset.UTC).minusDays(30) : content.getCreatedAt();
        long ageHours = Math.max(1, Duration.between(createdAt, LocalDateTime.now(ZoneOffset.UTC)).toHours());
        double freshness = 80.0 / Math.sqrt(ageHours + 12.0);
        return content.getUpCount() * 6.0
                + content.getCommentCount() * 2.5
                + content.getViewCount() * 0.45
                - content.getDownCount() * 3.0
                + freshness;
    }

    private String normalizeFeedMode(String mode) {
        if (!StringUtils.hasText(mode)) {
            return "all";
        }
        return switch (mode.trim().toLowerCase(Locale.ROOT)) {
            case "recommended", "for-you", "foryou", "untukmu" -> "recommended";
            case "trending", "popular" -> "trending";
            case "category", "kategori" -> "category";
            case "following", "followed" -> "following";
            default -> "all";
        };
    }

    private String normalizeSort(String sort) {
        if (!StringUtils.hasText(sort)) return "newest";
        return switch (sort.trim().toLowerCase(Locale.ROOT)) {
            case "oldest", "terlama" -> "oldest";
            case "popular", "terpopuler" -> "popular";
            default -> "newest";
        };
    }

    private int clampFeedLimit(int limit) {
        int requested = limit <= 0 ? DEFAULT_FEED_LIMIT : limit;
        return Math.max(1, Math.min(requested, MAX_FEED_LIMIT));
    }

    private Map<UUID, VoteDirection> resolveUserVotes(List<Content> contents, User viewer) {
        if (viewer == null || viewer.getUserID() == null || contents.isEmpty()) {
            return Map.of();
        }
        List<UUID> contentIds = contents.stream()
                .map(Content::getIdContent)
                .filter(Objects::nonNull)
                .toList();
        return voteRepository.findByContentIdInAndUserId(contentIds, viewer.getUserID()).stream()
                .collect(Collectors.toMap(ContentVote::getContentId, ContentVote::getVote, (first, ignored) -> first));
    }

    private void hydrateAuthorPhotos(List<Content> contents) {
        if (userRepository == null || contents.isEmpty()) {
            return;
        }
        Set<UUID> authorIds = contents.stream()
                .map(Content::getUser)
                .filter(Objects::nonNull)
                .map(User::getUserID)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (authorIds.isEmpty()) {
            return;
        }
        Map<UUID, String> photos = userRepository.findPhotosByUserIDIn(authorIds).stream()
                .filter(author -> author.getUserID() != null && author.getPhoto() != null)
                .collect(Collectors.toMap(User::getUserID, User::getPhoto, (first, ignored) -> first));
        contents.stream()
                .map(Content::getUser)
                .filter(Objects::nonNull)
                .forEach(author -> author.setPhoto(photos.get(author.getUserID())));
    }

    private boolean isPublished(Content content) {
        return content == null || content.getStatus() == null || "PUBLISHED".equalsIgnoreCase(content.getStatus());
    }

    private boolean canViewDraft(Content content, User viewer) {
        if (content == null || content.getStatus() == null || !"DRAFT".equalsIgnoreCase(content.getStatus())
                || viewer == null || viewer.getUserID() == null) return false;
        if (userService != null ? userService.isAdmin(viewer) : viewer.isAdmin()) return true;
        UUID authorId = content.getUser() == null ? null : content.getUser().getUserID();
        return authorId != null && authorId.equals(viewer.getUserID());
    }

    private String normalizeCategory(String category) {
        String clean = trimToLength(category, 60).replaceAll("\\s+", " ");
        if (!StringUtils.hasText(clean)) {
            return "General";
        }
        String key = clean.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if ("general".equals(key)) {
            return "General";
        }
        if ("lore".equals(key)) {
            return "Lore";
        }
        if ("speculation".equals(key) || "spekulasiteori".equals(key)) {
            return "Speculation";
        }
        if ("analisticpshycologic".equals(key) || "analyticpsychological".equals(key)) {
            return "Analistic Pshycologic";
        }
        if ("fannovel".equals(key)) {
            return "Fan-Novel";
        }
        if ("qna".equals(key) || "qa".equals(key) || "utas".equals(key)) {
            return "Utas";
        }
        return Arrays.stream(clean.split(" "))
                .filter(StringUtils::hasText)
                .map(part -> part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1).toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(" "));
    }

    private String trimToLength(String value, int maxLength) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    private record RecommendationProfile(
            Map<String, Integer> categoryWeights,
            Set<UUID> preferredAuthors,
            Set<UUID> interactedContentIds
    ) {
        boolean isEmpty() {
            return categoryWeights.isEmpty() && preferredAuthors.isEmpty();
        }
    }
}
