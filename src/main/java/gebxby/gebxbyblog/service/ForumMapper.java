package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.dto.ContentSummaryResponse;
import gebxby.gebxbyblog.dto.ContentStatsResponse;
import gebxby.gebxbyblog.dto.ContentRepostReferenceResponse;
import gebxby.gebxbyblog.dto.CurrentUserResponse;
import gebxby.gebxbyblog.dto.ProfileCardResponse;
import gebxby.gebxbyblog.dto.PublicUserResponse;
import gebxby.gebxbyblog.model.Content;
import gebxby.gebxbyblog.dto.ContentImageResponse;
import gebxby.gebxbyblog.model.ContentImage;
import gebxby.gebxbyblog.model.User;
import gebxby.gebxbyblog.model.VoteDirection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class ForumMapper {
    private static final int SUMMARY_BODY_LIMIT = 360;

    private final BadgeService badgeService;
    private final ProfileCardService profileCardService;

    public ForumMapper(BadgeService badgeService) {
        this(badgeService, null);
    }

    @Autowired
    public ForumMapper(BadgeService badgeService, ProfileCardService profileCardService) {
        this.badgeService = badgeService;
        this.profileCardService = profileCardService;
    }

    public PublicUserResponse toPublicUser(User user) {
        if (user == null) {
            return null;
        }
        return new PublicUserResponse(
                user.getUserID(),
                user.getName(),
                user.getUsername(),
                user.getPhoto(),
                user.getDesignation(),
                user.getMoto(),
                user.isSuspensionMarked(),
                user.getSuspendedUntil(),
                badgeService.effectiveBadges(user),
                activeCardSafely(user)
        );
    }

    public PublicUserResponse toPublicUserPreview(User user) {
        if (user == null) {
            return null;
        }
        String picture = isInlineImage(user.getPhoto()) ? null : user.getPhoto();
        return new PublicUserResponse(
                user.getUserID(), user.getName(), user.getUsername(), picture,
                user.getDesignation(), user.getMoto(), user.isSuspensionMarked(),
                user.getSuspendedUntil(), List.of(), null
        );
    }

    public CurrentUserResponse toCurrentUser(User user) {
        return new CurrentUserResponse(
                user.getUserID(),
                user.getName(),
                user.getUsername(),
                user.getEmail(),
                user.getPhoto(),
                user.getDesignation(),
                user.getMoto(),
                user.getRole(),
                user.isSuspensionMarked(),
                user.getSuspendedUntil(),
                badgeService.effectiveBadges(user),
                copyUuidSet(user.getBookmarkedContentIds()),
                copyUuidSet(user.getFollowingUserIds()),
                activeCardSafely(user),
                profileCardService == null ? List.of() : profileCardService.cardsForUser(user),
                user.isOnboardingComplete(),
                user.isCustomEmailDomainTrusted()
        );
    }

    private ProfileCardResponse activeCardSafely(User user) {
        if (profileCardService == null) {
            return null;
        }
        try {
            return profileCardService.activeCard(user);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private Set<UUID> copyUuidSet(Set<UUID> values) {
        return values == null ? Set.of() : new LinkedHashSet<>(values);
    }

    public ContentResponse toContentResponse(Content content, VoteDirection userVote) {
        return toContentResponse(content, userVote, false);
    }

    public ContentResponse toContentResponse(Content content, VoteDirection userVote, boolean includeImages) {
        return new ContentResponse(
                content.getIdContent(),
                content.getHead(),
                content.getSubtitle(),
                content.getParagrafs(),
                includeImages ? toImageResponses(content.getImages()) : List.of(),
                toCoverImageResponse(content.getImages()),
                toPublicUser(content.getUser()),
                categoryLabel(content.getKategori()),
                content.getCreatedAt(),
                content.getUpdatedAt(),
                content.getViewCount(),
                content.getUpCount(),
                content.getDownCount(),
                content.getCommentCount(),
                userVote == null ? VoteDirection.NONE : userVote,
                content.getStatus() == null ? "PUBLISHED" : content.getStatus(),
                content.getRepostType(),
                toRepostReference(content)
        );
    }

    public ContentSummaryResponse toContentSummaryResponse(Content content, VoteDirection userVote) {
        return new ContentSummaryResponse(
                content.getIdContent(),
                content.getHead(),
                content.getSubtitle(),
                summarizeBody(content.getParagrafs()),
                toCoverImageResponse(content.getImages()),
                toPublicUserForFeed(content.getUser()),
                categoryLabel(content.getKategori()),
                content.getCreatedAt(),
                content.getUpdatedAt(),
                content.getViewCount(),
                content.getUpCount(),
                content.getDownCount(),
                content.getCommentCount(),
                userVote == null ? VoteDirection.NONE : userVote,
                content.getStatus() == null ? "PUBLISHED" : content.getStatus(),
                content.getRepostType(),
                toRepostReference(content)
        );
    }

    private ContentRepostReferenceResponse toRepostReference(Content content) {
        var reference = content.getRepostReference();
        if (reference == null) return null;
        return new ContentRepostReferenceResponse(reference.getIdContent(), reference.getHead(),
                reference.getPreview(), categoryLabel(reference.getKategori()), reference.getCreatedAt(),
                toPublicUserPreview(reference.getUser()));
    }

    private String categoryLabel(String category) {
        if (category == null) {
            return null;
        }
        String key = category.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return "qna".equals(key) || "qa".equals(key) || "utas".equals(key) ? "Utas" : category;
    }

    private PublicUserResponse toPublicUserForFeed(User user) {
        if (user == null) {
            return null;
        }
        String picture = isInlineImage(user.getPhoto()) ? null : user.getPhoto();
        return new PublicUserResponse(
                user.getUserID(), user.getName(), user.getUsername(), picture,
                user.getDesignation(), user.getMoto(), user.isSuspensionMarked(),
                user.getSuspendedUntil(), badgeService.effectiveBadges(user), null
        );
    }

    private boolean isInlineImage(String value) {
        return value != null && value.regionMatches(true, 0, "data:image/", 0, "data:image/".length());
    }

    private ContentImageResponse toCoverImageResponse(List<ContentImage> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        ContentImage image = images.getFirst();
        String thumbnail = image.getThumbnail() == null || image.getThumbnail().isBlank()
                ? image.getData()
                : image.getThumbnail();
        if (thumbnail == null) {
            return null;
        }
        return new ContentImageResponse(
                image.getId(),
                thumbnail,
                thumbnail,
                image.getAlt(),
                image.getSize(),
                image.getMimeType(),
                image.getStorageProvider(),
                image.getStorageKey(),
                image.getThumbnailStorageKey(),
                image.getWidth(),
                image.getHeight()
        );
    }

    private List<ContentImageResponse> toImageResponses(List<ContentImage> images) {
        if (images == null || images.isEmpty()) {
            return List.of();
        }
        return images.stream()
                .map(image -> new ContentImageResponse(
                        image.getId(),
                        image.getData(),
                        image.getThumbnail(),
                        image.getAlt(),
                        image.getSize(),
                        image.getMimeType(),
                        image.getStorageProvider(),
                        image.getStorageKey(),
                        image.getThumbnailStorageKey(),
                        image.getWidth(),
                        image.getHeight()
                ))
                .toList();
    }

    public ContentStatsResponse toStatsResponse(Content content, long commentCount, VoteDirection userVote) {
        return new ContentStatsResponse(
                content.getIdContent(),
                content.getViewCount(),
                content.getUpCount(),
                content.getDownCount(),
                commentCount,
                userVote == null ? VoteDirection.NONE : userVote
        );
    }

    private String summarizeBody(String value) {
        if (value == null || value.length() <= SUMMARY_BODY_LIMIT) {
            return value;
        }
        int end = Math.max(0, value.lastIndexOf(' ', SUMMARY_BODY_LIMIT));
        if (end < 80) {
            end = SUMMARY_BODY_LIMIT;
        }
        return value.substring(0, end).trim() + "...";
    }
}
