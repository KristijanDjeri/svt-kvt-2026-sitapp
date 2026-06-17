package rs.ac.uns.ftn.sitapp.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.ConversationResponse;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.ConversationParticipant;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.ConversationType;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.ConversationRepository;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;

    @Transactional
    public ConversationResponse getOrCreateDirectConversation(User currentUser, Long participantId) {
        if (currentUser.getId().equals(participantId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot start conversation with yourself");
        }

        User participant = userRepository.findById(participantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (participant.getRegistrationStatus() != RegistrationStatus.APPROVED || participant.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        Conversation conversation = conversationRepository
                .findDirectConversationBetweenUsers(ConversationType.DIRECT, currentUser.getId(), participantId)
                .orElseGet(() -> createDirectConversation(currentUser, participant));

        return ConversationResponse.from(conversation);
    }

    private Conversation createDirectConversation(User currentUser, User participant) {
        Conversation conversation = Conversation.builder()
                .type(ConversationType.DIRECT)
                .build();

        ConversationParticipant currentParticipant = ConversationParticipant.builder()
                .conversation(conversation)
                .user(currentUser)
                .build();

        ConversationParticipant otherParticipant = ConversationParticipant.builder()
                .conversation(conversation)
                .user(participant)
                .build();

        conversation.getParticipants().add(currentParticipant);
        conversation.getParticipants().add(otherParticipant);

        return conversationRepository.save(conversation);
    }

}
