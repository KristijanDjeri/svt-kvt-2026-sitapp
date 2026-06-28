package rs.ac.uns.ftn.sitapp.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.MessageResponse;
import rs.ac.uns.ftn.sitapp.dto.SendMessageRequest;
import rs.ac.uns.ftn.sitapp.dto.UpdateMessageStatusRequest;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.entity.MessageStatus;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.DeliveryStatus;
import rs.ac.uns.ftn.sitapp.model.enums.MessageType;
import rs.ac.uns.ftn.sitapp.repository.ConversationParticipantRepository;
import rs.ac.uns.ftn.sitapp.repository.ConversationRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageStatusRepository;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;
    private final MessageRepository messageRepository;
    private final MessageStatusRepository messageStatusRepository;
    private final UserRepository userRepository;

    @Transactional
    public MessageResponse sendMessage(User currentUser, Long conversationId, SendMessageRequest request) {
        if (request.getReplyToId() != null && request.getForwardedFromId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be both a reply and a forward");
        }

        Conversation conversation = requireParticipantConversation(currentUser, conversationId);
        Message replyTo = resolveReplyTarget(conversationId, request.getReplyToId());
        Message forwardedFrom = resolveForwardSource(currentUser, request.getForwardedFromId());

        Message message = Message.builder()
                .conversation(conversation)
                .sender(currentUser)
                .content(request.getContent().trim())
                .type(MessageType.TEXT)
                .replyTo(replyTo)
                .forwardedFrom(forwardedFrom)
                .build();

        Message saved = messageRepository.save(message);
        createInitialStatuses(saved, conversationId, currentUser.getId());

        conversation.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.save(conversation);

        return MessageResponse.from(saved, DeliveryStatus.SENT);
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getMessages(User currentUser, Long conversationId, Long afterId) {
        requireParticipantConversation(currentUser, conversationId);

        List<Message> messages = messageRepository.findConversationMessages(conversationId, afterId);
        Map<Long, DeliveryStatus> deliveryStatuses = loadDeliveryStatuses(messages, currentUser.getId());

        return messages.stream()
                .map(message -> MessageResponse.from(
                        message,
                        resolveDeliveryStatus(message, currentUser.getId(), deliveryStatuses)))
                .toList();
    }

    @Transactional
    public MessageResponse updateMessageStatus(
            User currentUser,
            Long conversationId,
            Long messageId,
            UpdateMessageStatusRequest request) {
        requireParticipantConversation(currentUser, conversationId);

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!message.getConversation().getId().equals(conversationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        }

        if (message.getSender().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sender cannot update delivery status");
        }

        if (request.getStatus() == DeliveryStatus.SENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid delivery status");
        }

        MessageStatus messageStatus = messageStatusRepository.findByMessageIdAndUserId(messageId, currentUser.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message status not found"));

        if (!isValidStatusTransition(messageStatus.getStatus(), request.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status transition");
        }

        messageStatus.setStatus(request.getStatus());
        messageStatusRepository.save(messageStatus);

        return MessageResponse.from(message, messageStatus.getStatus());
    }

    private void createInitialStatuses(Message message, Long conversationId, Long senderId) {
        List<MessageStatus> statuses = conversationParticipantRepository
                .findOtherParticipantIds(conversationId, senderId)
                .stream()
                .map(recipientId -> MessageStatus.builder()
                        .message(message)
                        .user(userRepository.getReferenceById(recipientId))
                        .status(DeliveryStatus.SENT)
                        .build())
                .toList();

        messageStatusRepository.saveAll(statuses);
    }

    private Map<Long, DeliveryStatus> loadDeliveryStatuses(List<Message> messages, Long currentUserId) {
        List<Long> sentMessageIds = messages.stream()
                .filter(message -> message.getSender().getId().equals(currentUserId))
                .map(Message::getId)
                .toList();

        if (sentMessageIds.isEmpty()) {
            return Map.of();
        }

        return messageStatusRepository.findRecipientStatusesByMessageIds(sentMessageIds, currentUserId).stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> (DeliveryStatus) row[1],
                        (left, right) -> left.ordinal() >= right.ordinal() ? left : right));
    }

    private DeliveryStatus resolveDeliveryStatus(
            Message message,
            Long currentUserId,
            Map<Long, DeliveryStatus> deliveryStatuses) {
        if (!message.getSender().getId().equals(currentUserId)) {
            return null;
        }

        return deliveryStatuses.getOrDefault(message.getId(), DeliveryStatus.SENT);
    }

    private boolean isValidStatusTransition(DeliveryStatus current, DeliveryStatus next) {
        if (current == next) {
            return false;
        }

        return switch (current) {
            case SENT -> next == DeliveryStatus.DELIVERED || next == DeliveryStatus.READ;
            case DELIVERED -> next == DeliveryStatus.READ;
            case READ -> false;
        };
    }

    private Message resolveForwardSource(User currentUser, Long forwardedFromId) {
        if (forwardedFromId == null) {
            return null;
        }

        Message sourceMessage = messageRepository.findById(forwardedFromId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Forward source not found"));

        Long sourceConversationId = sourceMessage.getConversation().getId();
        if (!conversationParticipantRepository.existsByConversationIdAndUserId(sourceConversationId, currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot forward this message");
        }

        return sourceMessage;
    }

    private Message resolveReplyTarget(Long conversationId, Long replyToId) {
        if (replyToId == null) {
            return null;
        }

        Message replyTarget = messageRepository.findById(replyToId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply target not found"));

        if (!replyTarget.getConversation().getId().equals(conversationId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply target is not in this conversation");
        }

        return replyTarget;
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
