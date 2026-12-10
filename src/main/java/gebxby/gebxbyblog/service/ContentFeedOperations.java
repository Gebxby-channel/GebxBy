package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.dto.FeedResponse;
import gebxby.gebxbyblog.model.User;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

/** Read-side contract for timeline and profile feeds. */
public interface ContentFeedOperations {
    List<ContentResponse> findAll(User viewer);
    List<ContentResponse> findByCategory(String category, User viewer);
    List<ContentResponse> findByAuthor(UUID authorId, User viewer);
    List<ContentResponse> feed(String mode, String category, int limit, User viewer);
    FeedResponse feedPage(String mode, String category, int page, int limit, String sort, User viewer);
    FeedResponse profileFeedPage(UUID authorId, int page, int limit, String sort, boolean includeDrafts, User viewer);
    Page<ContentResponse> getPagedContent(int page, int size, String sortBy, String category, User viewer);
}
