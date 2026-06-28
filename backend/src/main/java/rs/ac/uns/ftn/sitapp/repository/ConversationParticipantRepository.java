package rs.ac.uns.ftn.sitapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.ConversationParticipant;

public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, Long> {

    boolean existsByConversationIdAndUserId(Long conversationId, Long userId);

    @Query("""
            SELECT cp.user.id FROM ConversationParticipant cp
            WHERE cp.conversation.id = :conversationId
            AND cp.user.id <> :userId
            """)
    List<Long> findOtherParticipantIds(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId);

    @Query("""
            SELECT cp.user.id FROM ConversationParticipant cp
            WHERE cp.conversation.id = :conversationId
            """)
    List<Long> findAllParticipantIds(@Param("conversationId") Long conversationId);

    void deleteByConversationIdAndUserId(Long conversationId, Long userId);

}
