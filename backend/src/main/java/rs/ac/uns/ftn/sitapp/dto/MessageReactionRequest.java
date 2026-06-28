package rs.ac.uns.ftn.sitapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MessageReactionRequest {

    @NotBlank
    @Size(min = 1, max = 32)
    private String emoji;

}
