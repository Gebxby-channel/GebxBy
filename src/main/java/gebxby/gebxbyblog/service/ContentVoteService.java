package gebxby.gebxbyblog.service;

import gebxby.gebxbyblog.dto.ContentResponse;
import gebxby.gebxbyblog.dto.ContentStatsResponse;
import gebxby.gebxbyblog.dto.VoteBatchResponse;
import gebxby.gebxbyblog.model.User;
import gebxby.gebxbyblog.model.VoteDirection;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Owns vote changes and vote-related reads. */
public interface ContentVoteService {
    ContentStatsResponse vote(UUID contentId, VoteDirection vote, User voter);
    VoteBatchResponse batchVotes(Collection<UUID> contentIds, User viewer);
    List<ContentResponse> findVotedByUser(User viewer, VoteDirection direction);
}
