package rs.ac.uns.ftn.sitapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.Message;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            LEFT JOIN FETCH m.replyTo rt
            LEFT JOIN FETCH rt.sender
            LEFT JOIN FETCH m.forwardedFrom ff
            LEFT JOIN FETCH ff.sender
            WHERE m.conversation.id = :conversationId
            AND (:afterId IS NULL OR m.id > :afterId)
            ORDER BY m.createdAt ASC
            """)
    List<Message> findConversationMessages(
            @Param("conversationId") Long conversationId,
            @Param("afterId") Long afterId);

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            LEFT JOIN FETCH m.replyTo rt
            LEFT JOIN FETCH rt.sender
            LEFT JOIN FETCH m.forwardedFrom ff
            LEFT JOIN FETCH ff.sender
            WHERE m.conversation.id = :conversationId
            AND LOWER(m.content) LIKE LOWER(CONCAT('%', :query, '%'))
            ORDER BY m.createdAt ASC
            """)
    List<Message> searchConversationMessages(
            @Param("conversationId") Long conversationId,
            @Param("query") String query);

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            JOIN FETCH m.conversation
            WHERE m.id IN (
                SELECT MAX(m2.id) FROM Message m2
                WHERE m2.conversation.id IN :conversationIds
                GROUP BY m2.conversation.id
            )
            """)
    List<Message> findLatestMessagesForConversations(@Param("conversationIds") List<Long> conversationIds);

}
