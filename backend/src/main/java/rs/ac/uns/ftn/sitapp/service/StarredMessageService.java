package rs.ac.uns.ftn.sitapp.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.MessageResponse;
import rs.ac.uns.ftn.sitapp.dto.StarredMessageResponse;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.entity.StarredMessage;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.repository.ConversationParticipantRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageRepository;
import rs.ac.uns.ftn.sitapp.repository.StarredMessageRepository;

@Service
@RequiredArgsConstructor
public class StarredMessageService {

    private final StarredMessageRepository starredMessageRepository;
    private final MessageRepository messageRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;
    private final MessageService messageService;

    @Transactional(readOnly = true)
    public List<StarredMessageResponse> listStarredMessages(User currentUser) {
        return starredMessageRepository.findByUserIdOrderByStarredAtDesc(currentUser.getId()).stream()
                .map(StarredMessageResponse::from)
                .toList();
    }

    @Transactional
    public MessageResponse starMessage(User currentUser, Long conversationId, Long messageId) {
        requireParticipantConversation(currentUser, conversationId);
        Message message = requireMessageInConversation(conversationId, messageId);

        if (starredMessageRepository.existsByUserIdAndMessageId(currentUser.getId(), messageId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Message already starred");
        }

        StarredMessage starredMessage = StarredMessage.builder()
                .user(currentUser)
                .message(message)
                .build();
        starredMessageRepository.save(starredMessage);

        return messageService.toMessageResponse(message, currentUser.getId());
    }

    @Transactional
    public MessageResponse unstarMessage(User currentUser, Long conversationId, Long messageId) {
        requireParticipantConversation(currentUser, conversationId);
        Message message = requireMessageInConversation(conversationId, messageId);

        StarredMessage starredMessage = starredMessageRepository
                .findByUserIdAndMessageId(currentUser.getId(), messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Starred message not found"));

        starredMessageRepository.delete(starredMessage);

        return messageService.toMessageResponse(message, currentUser.getId());
    }

    private Message requireMessageInConversation(Long conversationId, Long messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!message.getConversation().getId().equals(conversationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        }

        return message;
    }

    private void requireParticipantConversation(User currentUser, Long conversationId) {
        if (!conversationParticipantRepository.existsByConversationIdAndUserId(conversationId, currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
        }
    }

}
