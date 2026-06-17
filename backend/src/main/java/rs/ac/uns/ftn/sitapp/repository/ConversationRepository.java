package rs.ac.uns.ftn.sitapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.enums.ConversationType;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @Query("""
            SELECT DISTINCT c FROM Conversation c
            LEFT JOIN FETCH c.participants cp
            LEFT JOIN FETCH cp.user
            WHERE EXISTS (
                SELECT 1 FROM ConversationParticipant p
                WHERE p.conversation = c AND p.user.id = :userId
            )
            ORDER BY COALESCE(c.lastMessageAt, c.createdAt) DESC
            """)
    List<Conversation> findAllForUser(@Param("userId") Long userId);

    @Query("""
            SELECT DISTINCT c FROM Conversation c
            LEFT JOIN FETCH c.participants cp
            LEFT JOIN FETCH cp.user
            WHERE c.type = :type
            AND EXISTS (
                SELECT 1 FROM ConversationParticipant cp1
                WHERE cp1.conversation = c AND cp1.user.id = :userId1
            )
            AND EXISTS (
                SELECT 1 FROM ConversationParticipant cp2
                WHERE cp2.conversation = c AND cp2.user.id = :userId2
            )
            AND (SELECT COUNT(cp3) FROM ConversationParticipant cp3 WHERE cp3.conversation = c) = 2
            """)
    Optional<Conversation> findDirectConversationBetweenUsers(
            @Param("type") ConversationType type,
            @Param("userId1") Long userId1,
            @Param("userId2") Long userId2);

}
