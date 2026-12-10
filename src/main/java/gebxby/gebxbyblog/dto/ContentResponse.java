package gebxby.gebxbyblog.dto;

import gebxby.gebxbyblog.model.VoteDirection;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ContentResponse(
        UUID idContent,
        String head,
        String subtitle,
        String paragrafs,
        List<ContentImageResponse> images,
        ContentImageResponse coverImage,
        PublicUserResponse user,
        String kategori,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        long viewCount,
        int upCount,
        int downCount,
        long commentCount,
        VoteDirection userVote,
        String status,
        String repostType,
        ContentRepostReferenceResponse repostReference
) {
    public ContentResponse(UUID idContent, String head, String subtitle, String paragrafs,
                           List<ContentImageResponse> images, ContentImageResponse coverImage,
                           PublicUserResponse user, String kategori, LocalDateTime createdAt,
                           LocalDateTime updatedAt, long viewCount, int upCount, int downCount,
                           long commentCount, VoteDirection userVote, String status) {
        this(idContent, head, subtitle, paragrafs, images, coverImage, user, kategori, createdAt,
                updatedAt, viewCount, upCount, downCount, commentCount, userVote, status, null, null);
    }

    public ContentResponse(UUID idContent,
                           String head,
                           String subtitle,
                           String paragrafs,
                           PublicUserResponse user,
                           String kategori,
                           LocalDateTime createdAt,
                           LocalDateTime updatedAt,
                           long viewCount,
                           int upCount,
                           int downCount,
                           long commentCount,
                           VoteDirection userVote) {
        this(idContent, head, subtitle, paragrafs, List.of(), null, user, kategori, createdAt, updatedAt, viewCount, upCount, downCount, commentCount, userVote, "PUBLISHED", null, null);
    }

    public ContentResponse(UUID idContent,
                           String head,
                           String subtitle,
                           String paragrafs,
                           List<ContentImageResponse> images,
                           PublicUserResponse user,
                           String kategori,
                           LocalDateTime createdAt,
                           LocalDateTime updatedAt,
                           long viewCount,
                           int upCount,
                           int downCount,
                           long commentCount,
                           VoteDirection userVote) {
        this(idContent, head, subtitle, paragrafs, images, null, user, kategori, createdAt, updatedAt, viewCount, upCount, downCount, commentCount, userVote, "PUBLISHED", null, null);
    }
}
