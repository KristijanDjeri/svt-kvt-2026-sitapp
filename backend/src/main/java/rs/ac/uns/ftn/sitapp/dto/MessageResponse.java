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
    private MessagePreviewResponse replyTo;
    private MessagePreviewResponse forwardedFrom;
    private Instant createdAt;
    private DeliveryStatus deliveryStatus;

    public static MessageResponse from(Message message) {
        return from(message, null);
    }

    public static MessageResponse from(Message message, DeliveryStatus deliveryStatus) {
        MessagePreviewResponse replyTo = message.getReplyTo() != null
                ? MessagePreviewResponse.from(message.getReplyTo())
                : null;
        MessagePreviewResponse forwardedFrom = message.getForwardedFrom() != null
                ? MessagePreviewResponse.from(message.getForwardedFrom())
                : null;

        return new MessageResponse(
                message.getId(),
                message.getConversation().getId(),
                UserSearchResponse.from(message.getSender()),
                message.getContent(),
                message.getType(),
                replyTo,
                forwardedFrom,
                message.getCreatedAt(),
                deliveryStatus);
    }

}
