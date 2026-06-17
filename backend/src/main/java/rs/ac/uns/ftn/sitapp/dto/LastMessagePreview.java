package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.enums.MessageType;

@Getter
@AllArgsConstructor
public class LastMessagePreview {

    private Long id;
    private String content;
    private MessageType type;
    private Instant createdAt;
    private UserSearchResponse sender;

    public static LastMessagePreview from(Message message) {
        return new LastMessagePreview(
                message.getId(),
                message.getContent(),
                message.getType(),
                message.getCreatedAt(),
                UserSearchResponse.from(message.getSender()));
    }

}
