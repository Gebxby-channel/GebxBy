package gebxby.gebxbyblog.model;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.index.TextIndexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.time.LocalDateTime;

@Getter
@Setter
@Document(collection = "contents")
@CompoundIndexes({
        @CompoundIndex(name = "content_author_order_idx", def = "{'user.userID': 1, 'createdAt': -1}"),
        @CompoundIndex(name = "content_category_order_idx", def = "{'kategori': 1, 'createdAt': -1}"),
        @CompoundIndex(name = "content_view_order_idx", def = "{'viewCount': -1}"),
        @CompoundIndex(name = "content_up_order_idx", def = "{'upCount': -1}")
})
public class Content {
    @Id
    private UUID idContent;

    @TextIndexed(weight = 10)
    private String head;
    @TextIndexed(weight = 5)
    private String subtitle;
    @TextIndexed(weight = 1)
    private String paragrafs;
    private List<ContentImage> images = new ArrayList<>();
    private User user;

    @TextIndexed(weight = 2)
    private String kategori;

    @Indexed
    private String status = "PUBLISHED";

    @Indexed
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private long viewCount;
    private int upCount;
    private int downCount;
    private long commentCount;
    private String repostType;
    private ContentRepostReference repostReference;
}
