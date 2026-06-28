package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.GroupInviteLink;

@Getter
@AllArgsConstructor
public class GroupInviteLinkResponse {

    private String token;
    private Instant createdAt;
    private boolean active;

    public static GroupInviteLinkResponse from(GroupInviteLink link) {
        return new GroupInviteLinkResponse(
                link.getToken(),
                link.getCreatedAt(),
                link.isActive());
    }

}
