package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.enums.DeliveryStatus;
import rs.ac.uns.ftn.sitapp.model.enums.MessageType;

@Getter
@AllArgsConstructor
public class MessageResponse {

    private Long id;
    private Long conversationId;
    private UserSearchResponse sender;
    private String content;
    private MessageType type;
    private Instant createdAt;
    private DeliveryStatus deliveryStatus;

    public static MessageResponse from(Message message) {
        return from(message, null);
    }

    public static MessageResponse from(Message message, DeliveryStatus deliveryStatus) {
        return new MessageResponse(
                message.getId(),
                message.getConversation().getId(),
                UserSearchResponse.from(message.getSender()),
                message.getContent(),
                message.getType(),
                message.getCreatedAt(),
                deliveryStatus);
    }

}
