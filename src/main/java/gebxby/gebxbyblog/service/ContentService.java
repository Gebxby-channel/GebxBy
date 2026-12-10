package gebxby.gebxbyblog.service;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import gebxby.gebxbyblog.dto.AnalyticsResponse;
import gebxby.gebxbyblog.dto.ContentImageRequest;
import gebxby.gebxbyblog.dto.ContentRequest;
import gebxby.gebxbyblog.dto.ContentRepostRequest;
import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.dto.ContentStatsResponse;
import gebxby.gebxbyblog.dto.ContentProfileStatsResponse;
import gebxby.gebxbyblog.dto.FeedResponse;
import gebxby.gebxbyblog.dto.VoteBatchResponse;
import gebxby.gebxbyblog.model.User;
import gebxby.gebxbyblog.model.VoteDirection;

public interface ContentService {
    ContentResponse addContent(ContentRequest request, User author);
    ContentResponse repost(UUID contentId, ContentRepostRequest request, User author);
    ContentResponse saveDraft(UUID draftId, ContentRequest request, User author);
    ContentResponse publishDraft(UUID draftId, ContentRequest request, User author);
    default ContentResponse addContentFromDocx(MultipartFile file, String kategori, String title, User author) throws IOException {
        return addContentFromDocx(file, kategori, title, List.of(), author);
    }
    ContentResponse addContentFromDocx(MultipartFile file, String kategori, String title, List<ContentImageRequest> images, User author) throws IOException;
    List<ContentResponse> findAll(User viewer);
    List<ContentResponse> feed(String mode, String category, int limit, User viewer);
    default FeedResponse feedPage(String mode, String category, int page, int limit, User viewer) {
        return feedPage(mode, category, page, limit, "newest", viewer);
    }
    FeedResponse feedPage(String mode, String category, int page, int limit, String sort, User viewer);
    FeedResponse profileFeedPage(UUID authorId, int page, int limit, User viewer);
    default FeedResponse profileFeedPage(UUID authorId, int page, int limit, String sort, User viewer) {
        return profileFeedPage(authorId, page, limit, sort, false, viewer);
    }
    default FeedResponse profileFeedPage(UUID authorId, int page, int limit, String sort, boolean includeDrafts, User viewer) {
        return profileFeedPage(authorId, page, limit, viewer);
    }
    default ContentProfileStatsResponse getProfileStats(UUID authorId) {
        return new ContentProfileStatsResponse(0, 0, 0, 0, 0);
    }
    default ContentProfileStatsResponse getPublicProfileStats(UUID authorId) {
        ContentProfileStatsResponse stats = getProfileStats(authorId);
        return new ContentProfileStatsResponse(stats.writings(), 0, stats.up(), stats.comments(), stats.views());
    }
    List<ContentResponse> findByCategory(String category, User viewer);
    List<ContentResponse> findByAuthor(UUID userId, User viewer);
    ContentResponse findContentById(UUID id, User viewer, boolean incrementView);
    ContentStatsResponse recordView(UUID id, User viewer);
    ContentStatsResponse recordView(UUID id, User viewer, String readerKey);
    ContentResponse updateContent(UUID id, ContentRequest contentDetails, User actor);
    void deleteContent(UUID id, User actor);
    ContentStatsResponse getStats(UUID id, User viewer);
    ContentStatsResponse vote(UUID id, VoteDirection vote, User voter);
    VoteBatchResponse batchVotes(Collection<UUID> contentIds, User viewer);
    List<ContentResponse> findVotedByUser(User viewer, VoteDirection direction);
    List<String> findCategories();
    AnalyticsResponse getAnalytics(User viewer);
    Page<ContentResponse> getPagedContent(int page, int size, String sortBy, String category, User viewer);
}
