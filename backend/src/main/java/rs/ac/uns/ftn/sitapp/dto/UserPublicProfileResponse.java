package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.User;

@Getter
@AllArgsConstructor
public class UserPublicProfileResponse {

    private Long id;
    private String username;
    private String firstName;
    private String lastName;
    private String profilePicture;
    private String about;

    public static UserPublicProfileResponse from(User user) {
        return new UserPublicProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getProfilePicture(),
                user.getAbout());
    }

}
