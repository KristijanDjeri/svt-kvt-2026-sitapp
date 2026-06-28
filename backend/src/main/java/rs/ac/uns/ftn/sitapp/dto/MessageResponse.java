package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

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
    private List<ReactionSummaryResponse> reactions;
    private boolean starred;
    private String audioFileId;
    private Integer audioDurationSeconds;
    private Instant createdAt;
    private DeliveryStatus deliveryStatus;

    public static MessageResponse from(Message message) {
        return from(message, null, Collections.emptyList(), false);
    }

    public static MessageResponse from(Message message, DeliveryStatus deliveryStatus) {
        return from(message, deliveryStatus, Collections.emptyList(), false);
    }

    public static MessageResponse from(
            Message message,
            DeliveryStatus deliveryStatus,
            List<ReactionSummaryResponse> reactions) {
        return from(message, deliveryStatus, reactions, false);
    }

    public static MessageResponse from(
            Message message,
            DeliveryStatus deliveryStatus,
            List<ReactionSummaryResponse> reactions,
            boolean starred) {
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
                reactions,
                starred,
                message.getAudioFileId(),
                message.getAudioDurationSeconds(),
                message.getCreatedAt(),
                deliveryStatus);
    }

}
