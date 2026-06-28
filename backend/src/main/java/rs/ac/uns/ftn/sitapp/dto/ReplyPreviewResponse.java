package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Message;

@Getter
@AllArgsConstructor
public class ReplyPreviewResponse {

    private Long id;
    private UserSearchResponse sender;
    private String content;

    public static ReplyPreviewResponse from(Message message) {
        return new ReplyPreviewResponse(
                message.getId(),
                UserSearchResponse.from(message.getSender()),
                message.getContent());
    }

}
