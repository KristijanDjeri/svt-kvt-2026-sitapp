package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Group;

@Getter
@AllArgsConstructor
public class JoinGroupInviteResponse {

    private Long groupId;
    private Long conversationId;
    private String groupName;
    private boolean alreadyMember;

    public static JoinGroupInviteResponse from(Group group, boolean alreadyMember) {
        return new JoinGroupInviteResponse(
                group.getId(),
                group.getConversation().getId(),
                group.getName(),
                alreadyMember);
    }

}
