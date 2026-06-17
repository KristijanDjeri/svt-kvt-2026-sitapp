package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.User;

@Getter
@AllArgsConstructor
public class UserSearchResponse {

    private Long id;
    private String username;
    private String firstName;
    private String lastName;
    private String profilePicture;

    public static UserSearchResponse from(User user) {
        return new UserSearchResponse(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getProfilePicture());
    }

}
