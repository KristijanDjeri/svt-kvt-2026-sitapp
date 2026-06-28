package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.User;

@Getter
@AllArgsConstructor
public class BlockedUserResponse {

    private Long id;
    private String username;
    private String firstName;
    private String lastName;
    private String blockReason;
    private Instant blockDate;

    public static BlockedUserResponse from(User user) {
        return new BlockedUserResponse(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getBlockReason(),
                user.getBlockDate());
    }

}
