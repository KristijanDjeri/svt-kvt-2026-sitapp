package rs.ac.uns.ftn.sitapp.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.MessageResponse;
import rs.ac.uns.ftn.sitapp.dto.SendMessageRequest;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.MessageType;
import rs.ac.uns.ftn.sitapp.repository.ConversationParticipantRepository;
import rs.ac.uns.ftn.sitapp.repository.ConversationRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageRepository;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;
    private final MessageRepository messageRepository;

    @Transactional
    public MessageResponse sendMessage(User currentUser, Long conversationId, SendMessageRequest request) {
        Conversation conversation = requireParticipantConversation(currentUser, conversationId);

        Message message = Message.builder()
                .conversation(conversation)
                .sender(currentUser)
                .content(request.getContent().trim())
                .type(MessageType.TEXT)
                .build();

        Message saved = messageRepository.save(message);

        conversation.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.save(conversation);

        return MessageResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getMessages(User currentUser, Long conversationId, Long afterId) {
        requireParticipantConversation(currentUser, conversationId);

        return messageRepository.findConversationMessages(conversationId, afterId).stream()
                .map(MessageResponse::from)
                .toList();
    }

    private Conversation requireParticipantConversation(User currentUser, Long conversationId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        if (!conversationParticipantRepository.existsByConversationIdAndUserId(conversationId, currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
        }

        return conversation;
    }

}
