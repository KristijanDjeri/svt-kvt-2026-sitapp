package rs.ac.uns.ftn.sitapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.GroupMember;
import rs.ac.uns.ftn.sitapp.model.enums.GroupMemberRole;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    @Query("""
            SELECT gm FROM GroupMember gm
            JOIN FETCH gm.user
            WHERE gm.group.id = :groupId
            ORDER BY gm.role DESC, gm.user.firstName ASC, gm.user.lastName ASC
            """)
    List<GroupMember> findByGroupId(@Param("groupId") Long groupId);

    Optional<GroupMember> findByGroupIdAndUserId(Long groupId, Long userId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    boolean existsByGroupIdAndUserIdAndRole(Long groupId, Long userId, GroupMemberRole role);

    long countByGroupIdAndRole(Long groupId, GroupMemberRole role);

    long countByGroupId(Long groupId);

    void deleteByGroupIdAndUserId(Long groupId, Long userId);

}
