package gebxby.gebxbyblog.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class ContentRepostReference {
    private UUID idContent;
    private String head;
    private String preview;
    private String kategori;
    private LocalDateTime createdAt;
    private User user;
}
