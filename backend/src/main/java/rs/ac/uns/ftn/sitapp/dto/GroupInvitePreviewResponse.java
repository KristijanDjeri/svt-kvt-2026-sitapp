package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Group;

@Getter
@AllArgsConstructor
public class GroupInvitePreviewResponse {

    private GroupSummaryResponse group;
    private Long conversationId;
    private long memberCount;
    private boolean alreadyMember;

    public static GroupInvitePreviewResponse from(
            Group group,
            long memberCount,
            boolean alreadyMember) {
        return new GroupInvitePreviewResponse(
                GroupSummaryResponse.from(group),
                group.getConversation().getId(),
                memberCount,
                alreadyMember);
    }

}
