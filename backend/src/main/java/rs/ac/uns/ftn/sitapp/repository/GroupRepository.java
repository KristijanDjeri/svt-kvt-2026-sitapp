package rs.ac.uns.ftn.sitapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.Group;

public interface GroupRepository extends JpaRepository<Group, Long> {

    Optional<Group> findByConversationId(Long conversationId);

    Optional<Group> findByPicture(String picture);

    @Query("SELECT g FROM Group g WHERE g.conversation.id IN :conversationIds")
    List<Group> findByConversationIdIn(@Param("conversationIds") List<Long> conversationIds);

}
