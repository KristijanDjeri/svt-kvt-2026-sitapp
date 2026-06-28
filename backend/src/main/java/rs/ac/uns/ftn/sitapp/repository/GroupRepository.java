package rs.ac.uns.ftn.sitapp.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import rs.ac.uns.ftn.sitapp.model.entity.Group;

public interface GroupRepository extends JpaRepository<Group, Long> {

    Optional<Group> findByConversationId(Long conversationId);

}
