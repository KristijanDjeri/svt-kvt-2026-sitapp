package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.Role;

@Getter
@AllArgsConstructor
public class UserSummaryResponse {

    private Long id;
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    private Role role;

    public static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole());
    }

}
