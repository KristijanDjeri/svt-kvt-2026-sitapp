package rs.ac.uns.ftn.sitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RealtimeEventResponse {

    private String eventType;
    private MessageResponse message;
    private Long messageId;
    private Long conversationId;

    public static RealtimeEventResponse message(MessageResponse message) {
        return new RealtimeEventResponse(
                "MESSAGE",
                message,
                null,
                message.getConversationId());
    }

    public static RealtimeEventResponse messageDeleted(Long conversationId, Long messageId) {
        return new RealtimeEventResponse(
                "MESSAGE_DELETED",
                null,
                messageId,
                conversationId);
    }

    public static RealtimeEventResponse conversationUpdated(Long conversationId) {
        return new RealtimeEventResponse(
                "CONVERSATION_UPDATED",
                null,
                null,
                conversationId);
    }

}
