package rs.ac.uns.ftn.sitapp.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.MessageStatus;
import rs.ac.uns.ftn.sitapp.model.enums.DeliveryStatus;

public interface MessageStatusRepository extends JpaRepository<MessageStatus, Long> {

    List<MessageStatus> findByMessageIdIn(Collection<Long> messageIds);

    @Query("""
            SELECT ms.message.id, ms.status FROM MessageStatus ms
            WHERE ms.message.id IN :messageIds
            AND ms.user.id <> :senderId
            """)
    List<Object[]> findRecipientStatusesByMessageIds(
            @Param("messageIds") Collection<Long> messageIds,
            @Param("senderId") Long senderId);

    Optional<MessageStatus> findByMessageIdAndUserId(Long messageId, Long userId);

    @Query("""
            SELECT m.conversation.id, COUNT(ms) FROM MessageStatus ms
            JOIN ms.message m
            WHERE m.conversation.id IN :conversationIds
            AND ms.user.id = :userId
            AND ms.status <> :readStatus
            AND m.sender.id <> :userId
            GROUP BY m.conversation.id
            """)
    List<Object[]> countUnreadByConversationIds(
            @Param("conversationIds") List<Long> conversationIds,
            @Param("userId") Long userId,
            @Param("readStatus") DeliveryStatus readStatus);

}
