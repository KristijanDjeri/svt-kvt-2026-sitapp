package rs.ac.uns.ftn.sitapp.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import rs.ac.uns.ftn.sitapp.model.enums.GroupMemberRole;

@Getter
@Setter
public class UpdateGroupMemberRoleRequest {

    @NotNull
    private GroupMemberRole role;

}
