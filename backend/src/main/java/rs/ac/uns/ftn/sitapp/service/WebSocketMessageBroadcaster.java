package rs.ac.uns.ftn.sitapp.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.MessageResponse;

@Service
@RequiredArgsConstructor
public class WebSocketMessageBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    public void broadcast(Long conversationId, MessageResponse payload) {
        messagingTemplate.convertAndSend("/topic/conversation/" + conversationId, payload);
    }

}
