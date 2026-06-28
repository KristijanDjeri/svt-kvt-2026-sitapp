package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.GroupMember;
import rs.ac.uns.ftn.sitapp.model.enums.GroupMemberRole;

@Getter
@AllArgsConstructor
public class GroupMemberResponse {

    private UserSearchResponse user;
    private GroupMemberRole role;

    public static GroupMemberResponse from(GroupMember groupMember) {
        return new GroupMemberResponse(
                UserSearchResponse.from(groupMember.getUser()),
                groupMember.getRole());
    }

}
