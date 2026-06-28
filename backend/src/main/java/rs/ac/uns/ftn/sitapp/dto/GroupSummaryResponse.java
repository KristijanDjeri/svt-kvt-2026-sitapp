package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Group;

@Getter
@AllArgsConstructor
public class GroupSummaryResponse {

    private Long id;
    private String name;
    private String description;
    private String picture;

    public static GroupSummaryResponse from(Group group) {
        return new GroupSummaryResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                group.getPicture());
    }

}
