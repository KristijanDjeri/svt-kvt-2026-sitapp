package rs.ac.uns.ftn.sitapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendMessageRequest {

    @NotBlank
    @Size(max = 4000)
    private String content;

    private Long replyToId;

    private Long forwardedFromId;

}
