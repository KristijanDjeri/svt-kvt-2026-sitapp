package rs.ac.uns.ftn.sitapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.MessageReaction;

public interface MessageReactionRepository extends JpaRepository<MessageReaction, Long> {

    Optional<MessageReaction> findByMessageIdAndUserIdAndEmoji(Long messageId, Long userId, String emoji);

    @Query("""
            SELECT mr.emoji, mr.user.id
            FROM MessageReaction mr
            WHERE mr.message.id = :messageId
            """)
    List<Object[]> findReactionsByMessageId(@Param("messageId") Long messageId);

    @Query("""
            SELECT mr.message.id, mr.emoji, COUNT(mr.id),
                   MAX(CASE WHEN mr.user.id = :userId THEN 1 ELSE 0 END)
            FROM MessageReaction mr
            WHERE mr.message.id IN :messageIds
            GROUP BY mr.message.id, mr.emoji
            ORDER BY mr.message.id ASC, COUNT(mr.id) DESC, mr.emoji ASC
            """)
    List<Object[]> findReactionSummariesByMessageIds(
            @Param("messageIds") List<Long> messageIds,
            @Param("userId") Long userId);

}
