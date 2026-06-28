package rs.ac.uns.ftn.sitapp.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import rs.ac.uns.ftn.sitapp.model.entity.GroupInviteLink;

public interface GroupInviteLinkRepository extends JpaRepository<GroupInviteLink, Long> {

    Optional<GroupInviteLink> findByTokenAndActiveTrue(String token);

    Optional<GroupInviteLink> findByGroupIdAndActiveTrue(Long groupId);

}
