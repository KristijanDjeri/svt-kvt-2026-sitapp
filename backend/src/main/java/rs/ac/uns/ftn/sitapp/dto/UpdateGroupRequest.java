package rs.ac.uns.ftn.sitapp.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateGroupRequest {

    @Size(max = 255)
    private String name;

    @Size(max = 1000)
    private String description;

}
