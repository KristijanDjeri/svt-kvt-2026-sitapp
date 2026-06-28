package rs.ac.uns.ftn.sitapp.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AudioUploadResponse;
import rs.ac.uns.ftn.sitapp.dto.MessageResponse;
import rs.ac.uns.ftn.sitapp.dto.ReactionSummaryResponse;
import rs.ac.uns.ftn.sitapp.dto.SendMessageRequest;
import rs.ac.uns.ftn.sitapp.dto.UpdateMessageStatusRequest;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.entity.MessageReaction;
import rs.ac.uns.ftn.sitapp.model.entity.MessageStatus;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.DeliveryStatus;
import rs.ac.uns.ftn.sitapp.model.enums.MessageType;
import rs.ac.uns.ftn.sitapp.repository.ConversationParticipantRepository;
import rs.ac.uns.ftn.sitapp.repository.ConversationRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageReactionRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageRepository;
import rs.ac.uns.ftn.sitapp.repository.MessageStatusRepository;
import rs.ac.uns.ftn.sitapp.repository.StarredMessageRepository;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class MessageService {

    private static final String VOICE_MESSAGE_CONTENT = "🎤 Glasovna poruka";
    private static final int MIN_VOICE_DURATION_SECONDS = 1;
    private static final int MAX_VOICE_DURATION_SECONDS = 300;

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;
    private final MessageRepository messageRepository;
    private final MessageStatusRepository messageStatusRepository;
    private final MessageReactionRepository messageReactionRepository;
    private final StarredMessageRepository starredMessageRepository;
    private final UserRepository userRepository;
    private final WebSocketMessageBroadcaster webSocketMessageBroadcaster;
    private final AudioServiceClient audioServiceClient;
    private final UserActivityService userActivityService;

    @Transactional
    public MessageResponse sendMessage(User currentUser, Long conversationId, SendMessageRequest request) {
        if (request.getReplyToId() != null && request.getForwardedFromId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be both a reply and a forward");
        }

        Conversation conversation = requireParticipantConversation(currentUser, conversationId);
        Message replyTo = resolveReplyTarget(conversationId, request.getReplyToId());
        Message forwardedFrom = resolveForwardSource(currentUser, request.getForwardedFromId());

        if (forwardedFrom != null && forwardedFrom.getType() == MessageType.VOICE) {
            return forwardVoiceMessage(
                    currentUser,
                    conversation,
                    forwardedFrom,
                    replyTo);
        }

        Message message = Message.builder()
                .conversation(conversation)
                .sender(currentUser)
                .content(request.getContent().trim())
                .type(MessageType.TEXT)
                .replyTo(replyTo)
                .forwardedFrom(forwardedFrom)
                .build();

        return persistAndBroadcastMessage(conversation, message, currentUser.getId());
    }

    @Transactional
    public void deleteMessage(User currentUser, Long conversationId, Long messageId) {
        requireParticipantConversation(currentUser, conversationId);
        Message message = requireMessageInConversation(conversationId, messageId);

        if (message.getType() == MessageType.SYSTEM) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "System messages cannot be deleted");
        }

        if (!message.getSender().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can delete this message");
        }

        if (message.getType() == MessageType.VOICE && message.getAudioFileId() != null) {
            audioServiceClient.deleteAudioBestEffort(message.getAudioFileId());
        }

        Long deletedMessageId = message.getId();
        messageRepository.delete(message);
        updateConversationLastMessage(conversationId);

        List<Long> participantIds = conversationParticipantRepository.findAllParticipantIds(conversationId);
        webSocketMessageBroadcaster.broadcastMessageDeleted(conversationId, deletedMessageId);
        webSocketMessageBroadcaster.notifyConversationListUpdated(participantIds, conversationId);
        userActivityService.markActive(currentUser.getId());
    }

    @Transactional
    public MessageResponse sendVoiceMessage(
            User currentUser,
            Long conversationId,
            MultipartFile audio,
            int durationSeconds,
            Long replyToId) {
        if (durationSeconds < MIN_VOICE_DURATION_SECONDS || durationSeconds > MAX_VOICE_DURATION_SECONDS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid voice message duration");
        }

        Conversation conversation = requireParticipantConversation(currentUser, conversationId);
        Message replyTo = resolveReplyTarget(conversationId, replyToId);
        List<Long> participantIds = conversationParticipantRepository.findAllParticipantIds(conversationId);

        AudioUploadResponse uploadResponse = audioServiceClient.uploadVoiceMessage(
                audio,
                durationSeconds,
                conversationId,
                participantIds);

        Message message = Message.builder()
                .conversation(conversation)
                .sender(currentUser)
                .content(VOICE_MESSAGE_CONTENT)
                .type(MessageType.VOICE)
                .replyTo(replyTo)
                .audioFileId(uploadResponse.getFileId())
                .audioDurationSeconds(uploadResponse.getDurationSeconds() != null
                        ? uploadResponse.getDurationSeconds()
                        : durationSeconds)
                .build();

        return persistAndBroadcastMessage(conversation, message, currentUser.getId());
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getMessages(
            User currentUser,
            Long conversationId,
            Long afterId,
            String query) {
        requireParticipantConversation(currentUser, conversationId);
        userActivityService.markActive(currentUser.getId());

        List<Message> messages;
        if (query != null && !query.trim().isEmpty()) {
            messages = messageRepository.searchConversationMessages(conversationId, query.trim(), afterId);
        } else {
            messages = messageRepository.findConversationMessages(conversationId, afterId);
        }

        return mapToResponses(messages, currentUser.getId());
    }

    public MessageResponse toMessageResponse(Message message, Long currentUserId) {
        return buildMessageResponse(message, currentUserId);
    }

    @Transactional
    public MessageResponse addReaction(
            User currentUser,
            Long conversationId,
            Long messageId,
            String emoji) {
        requireParticipantConversation(currentUser, conversationId);
        Message message = requireMessageInConversation(conversationId, messageId);
        String normalizedEmoji = emoji.trim();

        if (messageReactionRepository
                .findByMessageIdAndUserIdAndEmoji(messageId, currentUser.getId(), normalizedEmoji)
                .isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reaction already exists");
        }

        MessageReaction reaction = MessageReaction.builder()
                .message(message)
                .user(currentUser)
                .emoji(normalizedEmoji)
                .build();
        try {
            messageReactionRepository.saveAndFlush(reaction);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reaction already exists");
        }

        MessageResponse response = buildMessageResponse(message, currentUser.getId());
        broadcastMessageUpdateToParticipants(conversationId, message);

        return response;
    }

    @Transactional
    public MessageResponse removeReaction(
            User currentUser,
            Long conversationId,
            Long messageId,
            String emoji) {
        requireParticipantConversation(currentUser, conversationId);
        Message message = requireMessageInConversation(conversationId, messageId);
        String normalizedEmoji = emoji.trim();

        MessageReaction reaction = messageReactionRepository
                .findByMessageIdAndUserIdAndEmoji(messageId, currentUser.getId(), normalizedEmoji)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found"));

        messageReactionRepository.delete(reaction);

        MessageResponse response = buildMessageResponse(message, currentUser.getId());
        broadcastMessageUpdateToParticipants(conversationId, message);

        return response;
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

        MessageResponse response = buildMessageResponse(message, currentUser.getId());
        broadcastMessageUpdateToParticipants(conversationId, message);

        return response;
    }

    @Transactional
    public void publishSystemMessage(User actor, Conversation conversation, String content) {
        Message message = Message.builder()
                .conversation(conversation)
                .sender(actor)
                .content(content)
                .type(MessageType.SYSTEM)
                .build();

        Message saved = messageRepository.save(message);
        createInitialStatuses(saved, conversation.getId(), actor.getId());

        conversation.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.save(conversation);

        webSocketMessageBroadcaster.broadcastMessage(
                conversation.getId(),
                toMessageResponse(saved, actor.getId()));
        webSocketMessageBroadcaster.notifyConversationListUpdated(
                conversationParticipantRepository.findAllParticipantIds(conversation.getId()),
                conversation.getId());
    }

    private MessageResponse forwardVoiceMessage(
            User currentUser,
            Conversation conversation,
            Message forwardedFrom,
            Message replyTo) {
        if (forwardedFrom.getAudioFileId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Voice message is missing audio data");
        }

        int durationSeconds = forwardedFrom.getAudioDurationSeconds() != null
                ? forwardedFrom.getAudioDurationSeconds()
                : MIN_VOICE_DURATION_SECONDS;
        List<Long> participantIds = conversationParticipantRepository.findAllParticipantIds(conversation.getId());
        byte[] audioBytes = audioServiceClient.downloadAudio(forwardedFrom.getAudioFileId());
        AudioUploadResponse uploadResponse = audioServiceClient.uploadVoiceBytes(
                audioBytes,
                forwardedFrom.getAudioFileId() + ".webm",
                durationSeconds,
                conversation.getId(),
                participantIds);

        Message message = Message.builder()
                .conversation(conversation)
                .sender(currentUser)
                .content(VOICE_MESSAGE_CONTENT)
                .type(MessageType.VOICE)
                .replyTo(replyTo)
                .forwardedFrom(forwardedFrom)
                .audioFileId(uploadResponse.getFileId())
                .audioDurationSeconds(uploadResponse.getDurationSeconds() != null
                        ? uploadResponse.getDurationSeconds()
                        : durationSeconds)
                .build();

        return persistAndBroadcastMessage(conversation, message, currentUser.getId());
    }

    private MessageResponse persistAndBroadcastMessage(Conversation conversation, Message message, Long senderId) {
        Message saved = messageRepository.save(message);
        createInitialStatuses(saved, conversation.getId(), senderId);

        conversation.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.save(conversation);

        List<Long> participantIds = conversationParticipantRepository.findAllParticipantIds(conversation.getId());
        MessageResponse response = MessageResponse.from(saved, DeliveryStatus.SENT);
        webSocketMessageBroadcaster.broadcastMessage(conversation.getId(), response);
        webSocketMessageBroadcaster.notifyConversationListUpdated(participantIds, conversation.getId());
        userActivityService.markActive(senderId);

        return response;
    }

    private void updateConversationLastMessage(Long conversationId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        messageRepository.findLatestMessagesForConversations(List.of(conversationId)).stream()
                .findFirst()
                .ifPresentOrElse(
                        latest -> conversation.setLastMessageAt(latest.getCreatedAt()),
                        () -> conversation.setLastMessageAt(null));
        conversationRepository.save(conversation);
    }

    private List<MessageResponse> mapToResponses(List<Message> messages, Long currentUserId) {
        if (messages.isEmpty()) {
            return List.of();
        }

        Map<Long, DeliveryStatus> deliveryStatuses = loadDeliveryStatuses(messages, currentUserId);
        Map<Long, List<ReactionSummaryResponse>> reactions = loadReactionSummaries(messages, currentUserId);
        Set<Long> starredMessageIds = loadStarredMessageIds(messages, currentUserId);

        return messages.stream()
                .map(message -> MessageResponse.from(
                        message,
                        resolveDeliveryStatus(message, currentUserId, deliveryStatuses),
                        reactions.getOrDefault(message.getId(), Collections.emptyList()),
                        starredMessageIds.contains(message.getId())))
                .toList();
    }

    private MessageResponse buildMessageResponse(Message message, Long currentUserId) {
        return mapToResponses(List.of(message), currentUserId).get(0);
    }

    private void broadcastMessageUpdateToParticipants(Long conversationId, Message message) {
        List<Long> participantIds = conversationParticipantRepository.findAllParticipantIds(conversationId);
        if (participantIds.isEmpty()) {
            return;
        }

        Map<Long, List<ReactionSummaryResponse>> reactionsByParticipant =
                loadReactionSummariesForParticipants(message.getId(), participantIds);
        Set<Long> starredUserIds = starredMessageRepository.findUserIdsByMessageId(message.getId());
        Long senderId = message.getSender().getId();
        DeliveryStatus senderDeliveryStatus = resolveDeliveryStatus(
                message,
                senderId,
                loadDeliveryStatuses(List.of(message), senderId));

        for (Long participantId : participantIds) {
            webSocketMessageBroadcaster.broadcastMessageToParticipant(
                    conversationId,
                    participantId,
                    MessageResponse.from(
                            message,
                            participantId.equals(senderId) ? senderDeliveryStatus : null,
                            reactionsByParticipant.getOrDefault(participantId, Collections.emptyList()),
                            starredUserIds.contains(participantId)));
        }
    }

    private Map<Long, List<ReactionSummaryResponse>> loadReactionSummariesForParticipants(
            Long messageId,
            List<Long> participantIds) {
        Map<String, Long> countsByEmoji = new HashMap<>();
        Map<String, Set<Long>> usersByEmoji = new HashMap<>();

        for (Object[] row : messageReactionRepository.findReactionsByMessageId(messageId)) {
            String emoji = (String) row[0];
            Long userId = (Long) row[1];
            countsByEmoji.merge(emoji, 1L, Long::sum);
            usersByEmoji.computeIfAbsent(emoji, ignored -> new HashSet<>()).add(userId);
        }

        List<String> sortedEmojis = countsByEmoji.keySet().stream()
                .sorted(Comparator
                        .comparing((String emoji) -> countsByEmoji.get(emoji)).reversed()
                        .thenComparing(Comparator.naturalOrder()))
                .toList();

        Map<Long, List<ReactionSummaryResponse>> reactionsByParticipant = new HashMap<>();
        for (Long participantId : participantIds) {
            List<ReactionSummaryResponse> summaries = sortedEmojis.stream()
                    .map(emoji -> new ReactionSummaryResponse(
                            emoji,
                            countsByEmoji.get(emoji),
                            usersByEmoji.get(emoji).contains(participantId)))
                    .toList();
            reactionsByParticipant.put(participantId, summaries);
        }

        return reactionsByParticipant;
    }

    private Map<Long, List<ReactionSummaryResponse>> loadReactionSummaries(
            List<Message> messages,
            Long currentUserId) {
        List<Long> messageIds = messages.stream().map(Message::getId).toList();
        if (messageIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, List<ReactionSummaryResponse>> reactionsByMessageId = new HashMap<>();
        for (Object[] row : messageReactionRepository.findReactionSummariesByMessageIds(messageIds, currentUserId)) {
            Long messageId = (Long) row[0];
            String reactionEmoji = (String) row[1];
            long count = (Long) row[2];
            boolean reactedByCurrentUser = ((Number) row[3]).longValue() > 0;

            reactionsByMessageId
                    .computeIfAbsent(messageId, ignored -> new ArrayList<>())
                    .add(new ReactionSummaryResponse(reactionEmoji, count, reactedByCurrentUser));
        }

        return reactionsByMessageId;
    }

    private Set<Long> loadStarredMessageIds(List<Message> messages, Long currentUserId) {
        List<Long> messageIds = messages.stream().map(Message::getId).toList();
        if (messageIds.isEmpty()) {
            return Set.of();
        }

        return starredMessageRepository.findStarredMessageIds(currentUserId, messageIds);
    }

    private Message requireMessageInConversation(Long conversationId, Long messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!message.getConversation().getId().equals(conversationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        }

        return message;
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
