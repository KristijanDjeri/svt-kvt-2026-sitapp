package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Group;
import rs.ac.uns.ftn.sitapp.model.entity.GroupMember;

@Getter
@AllArgsConstructor
public class GroupResponse {

    private Long id;
    private Long conversationId;
    private String name;
    private String description;
    private String picture;
    private UserSearchResponse createdBy;
    private Instant createdAt;
    private List<GroupMemberResponse> members;

    public static GroupResponse from(Group group, List<GroupMember> members) {
        return new GroupResponse(
                group.getId(),
                group.getConversation().getId(),
                group.getName(),
                group.getDescription(),
                group.getPicture(),
                UserSearchResponse.from(group.getCreatedBy()),
                group.getConversation().getCreatedAt(),
                members.stream().map(GroupMemberResponse::from).toList());
    }

}
