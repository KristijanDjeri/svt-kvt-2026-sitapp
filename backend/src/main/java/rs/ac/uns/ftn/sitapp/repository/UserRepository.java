package rs.ac.uns.ftn.sitapp.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByProfilePicture(String profilePicture);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    List<User> findByRegistrationStatusOrderByCreatedAtAsc(RegistrationStatus registrationStatus);

    List<User> findByRegistrationStatusAndBlockedFalseOrderByUsernameAsc(RegistrationStatus registrationStatus);

    @Query("""
            SELECT u FROM User u
            WHERE u.id <> :currentUserId
            AND u.registrationStatus = :status
            AND u.blocked = false
            AND (
                LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%'))
                OR u.phone LIKE CONCAT('%', :query, '%')
            )
            AND (:hasPhoto = false OR u.profilePicture IS NOT NULL)
            AND (:filterByActiveSince = false OR u.lastActive >= :activeSince)
            ORDER BY u.username
            """)
    List<User> searchUsers(
            @Param("currentUserId") Long currentUserId,
            @Param("query") String query,
            @Param("status") RegistrationStatus status,
            @Param("hasPhoto") boolean hasPhoto,
            @Param("filterByActiveSince") boolean filterByActiveSince,
            @Param("activeSince") Instant activeSince);

    List<User> findByBlockedTrueOrderByBlockDateDesc();

    @Modifying
    @Query("""
            UPDATE User u
            SET u.lastActive = :activeAt
            WHERE u.id = :userId
            """)
    void updateLastActive(@Param("userId") Long userId, @Param("activeAt") Instant activeAt);

}
