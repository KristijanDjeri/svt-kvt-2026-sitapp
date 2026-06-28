package rs.ac.uns.ftn.sitapp.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.StarredMessage;

public interface StarredMessageRepository extends JpaRepository<StarredMessage, Long> {

    boolean existsByUserIdAndMessageId(Long userId, Long messageId);

    Optional<StarredMessage> findByUserIdAndMessageId(Long userId, Long messageId);

    @Query("""
            SELECT sm.message.id
            FROM StarredMessage sm
            WHERE sm.user.id = :userId
            AND sm.message.id IN :messageIds
            """)
    Set<Long> findStarredMessageIds(
            @Param("userId") Long userId,
            @Param("messageIds") List<Long> messageIds);

    @Query("""
            SELECT sm.user.id
            FROM StarredMessage sm
            WHERE sm.message.id = :messageId
            """)
    Set<Long> findUserIdsByMessageId(@Param("messageId") Long messageId);

    @Query("""
            SELECT sm FROM StarredMessage sm
            JOIN FETCH sm.message m
            JOIN FETCH m.sender
            JOIN FETCH m.conversation
            WHERE sm.user.id = :userId
            ORDER BY sm.starredAt DESC
            """)
    List<StarredMessage> findByUserIdOrderByStarredAtDesc(@Param("userId") Long userId);

}
