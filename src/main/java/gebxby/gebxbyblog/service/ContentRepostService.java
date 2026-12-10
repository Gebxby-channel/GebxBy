package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentRepostRequest;
import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.model.User;

import java.util.UUID;

/** Owns repost and quote creation. */
public interface ContentRepostService {
    ContentResponse repost(UUID contentId, ContentRepostRequest request, User author);
}
