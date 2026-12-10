package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentImageRequest;
import gebxby.gebxbyblog.dto.ContentRequest;
import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.model.User;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Owns publication and draft lifecycle operations. */
public interface ContentPublishService {
    ContentResponse publish(ContentRequest request, User author);
    ContentResponse saveDraft(UUID draftId, ContentRequest request, User author);
    ContentResponse publishDraft(UUID draftId, ContentRequest request, User author);
    ContentResponse publishDocx(MultipartFile file, String category, String title,
                                List<ContentImageRequest> images, User author) throws IOException;
}
