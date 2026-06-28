package rs.ac.uns.ftn.sitapp.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.ConversationListItemResponse;
import rs.ac.uns.ftn.sitapp.dto.ConversationResponse;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.ConversationParticipant;
import rs.ac.uns.ftn.sitapp.model.entity.Group;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.ConversationType;
import rs.ac.uns.ftn.sitapp.model.enums.DeliveryStatus;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.ConversationRepository;
import rs.ac.uns.ftn.sitapp.repository.GroupRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageStatusRepository;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final GroupRepository groupRepository;
    private final MessageRepository messageRepository;
    private final MessageStatusRepository messageStatusRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ConversationListItemResponse> listConversations(User currentUser) {
        List<Conversation> conversations = conversationRepository.findAllForUser(currentUser.getId()).stream()
                .sorted(Comparator.comparing(
                        (Conversation conversation) -> conversation.getLastMessageAt() != null
                                ? conversation.getLastMessageAt()
                                : conversation.getCreatedAt())
                        .reversed())
                .toList();

        if (conversations.isEmpty()) {
            return List.of();
        }

        List<Long> conversationIds = conversations.stream()
                .map(Conversation::getId)
                .toList();

        Map<Long, Message> lastMessages = messageRepository.findLatestMessagesForConversations(conversationIds).stream()
                .collect(Collectors.toMap(message -> message.getConversation().getId(), message -> message));

        Map<Long, Long> unreadCounts = messageStatusRepository
                .countUnreadByConversationIds(conversationIds, currentUser.getId(), DeliveryStatus.READ)
                .stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> (Long) row[1]));

        Map<Long, Group> groupsByConversationId = groupRepository.findByConversationIdIn(conversationIds).stream()
                .collect(Collectors.toMap(group -> group.getConversation().getId(), group -> group));

        return conversations.stream()
                .map(conversation -> ConversationListItemResponse.from(
                        conversation,
                        lastMessages.get(conversation.getId()),
                        unreadCounts.getOrDefault(conversation.getId(), 0L),
                        groupsByConversationId.get(conversation.getId())))
                .toList();
    }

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
