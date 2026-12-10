package gebxby.gebxbyblog.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ContentRepostReferenceResponse(
        UUID idContent,
        String head,
        String preview,
        String kategori,
        LocalDateTime createdAt,
        PublicUserResponse user
) {
}
