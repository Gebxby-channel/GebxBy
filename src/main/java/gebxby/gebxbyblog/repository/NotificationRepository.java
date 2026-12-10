package gebxby.gebxbyblog.repository;

import gebxby.gebxbyblog.model.Notification;
import gebxby.gebxbyblog.model.NotificationType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends MongoRepository<Notification, UUID> {
    List<Notification> findByRecipientUserIdAndExpiresAtAfterOrderByCreatedAtDesc(UUID recipientUserId, LocalDateTime now, Pageable pageable);

    List<Notification> findByRecipientUserIdAndTypeAndExpiresAtAfterOrderByCreatedAtDesc(UUID recipientUserId, NotificationType type, LocalDateTime now, Pageable pageable);

    long countByRecipientUserIdAndReadFalseAndExpiresAtAfter(UUID recipientUserId, LocalDateTime now);

    @Query("{ 'recipientUserId': ?0, 'read': false, 'expiresAt': { '$gt': ?1 } }")
    @Update("{ '$set': { 'read': true, 'readAt': ?1 } }")
    long markAllUnreadAsRead(UUID recipientUserId, LocalDateTime now);

    Optional<Notification> findByIdAndRecipientUserId(UUID id, UUID recipientUserId);

    long deleteByRecipientUserId(UUID recipientUserId);

    void deleteByExpiresAtBefore(LocalDateTime cutoff);
}
