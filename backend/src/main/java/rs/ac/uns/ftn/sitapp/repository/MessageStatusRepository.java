package rs.ac.uns.ftn.sitapp.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import rs.ac.uns.ftn.sitapp.model.entity.MessageStatus;

public interface MessageStatusRepository extends JpaRepository<MessageStatus, Long> {

    List<MessageStatus> findByMessageIdIn(Collection<Long> messageIds);

    Optional<MessageStatus> findByMessageIdAndUserId(Long messageId, Long userId);

}
