package gebxby.gebxbyblog.dto;

import gebxby.gebxbyblog.model.VoteDirection;

import java.time.LocalDateTime;
import java.util.UUID;

public record ContentSummaryResponse(
        UUID idContent,
        String head,
        String subtitle,
        String paragrafs,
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
    public ContentSummaryResponse(UUID idContent, String head, String subtitle, String paragrafs,
                                  ContentImageResponse coverImage, PublicUserResponse user,
                                  String kategori, LocalDateTime createdAt, LocalDateTime updatedAt,
                                  long viewCount, int upCount, int downCount, long commentCount,
                                  VoteDirection userVote, String status) {
        this(idContent, head, subtitle, paragrafs, coverImage, user, kategori, createdAt, updatedAt,
                viewCount, upCount, downCount, commentCount, userVote, status, null, null);
    }
}
