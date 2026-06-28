package rs.ac.uns.ftn.sitapp.service;

import java.util.List;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.MessageResponse;
import rs.ac.uns.ftn.sitapp.dto.RealtimeEventResponse;

@Service
@RequiredArgsConstructor
public class WebSocketMessageBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    public void broadcastMessage(Long conversationId, MessageResponse payload) {
        messagingTemplate.convertAndSend(
                "/topic/conversation/" + conversationId,
                RealtimeEventResponse.message(payload));
    }

    public void broadcastMessageToParticipant(Long conversationId, Long userId, MessageResponse payload) {
        messagingTemplate.convertAndSend(
                "/topic/user/" + userId + "/conversation/" + conversationId,
                RealtimeEventResponse.message(payload));
    }

    public void broadcastMessageDeleted(Long conversationId, Long messageId) {
        messagingTemplate.convertAndSend(
                "/topic/conversation/" + conversationId,
                RealtimeEventResponse.messageDeleted(conversationId, messageId));
    }

    public void notifyConversationListUpdated(List<Long> participantUserIds, Long conversationId) {
        RealtimeEventResponse event = RealtimeEventResponse.conversationUpdated(conversationId);
        for (Long userId : participantUserIds) {
            messagingTemplate.convertAndSend("/topic/user/" + userId + "/conversations", event);
        }
    }

}
