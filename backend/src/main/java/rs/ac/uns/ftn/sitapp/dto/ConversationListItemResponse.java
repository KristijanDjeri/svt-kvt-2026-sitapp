package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.Group;
import rs.ac.uns.ftn.sitapp.model.entity.Message;
import rs.ac.uns.ftn.sitapp.model.enums.ConversationType;

@Getter
@AllArgsConstructor
public class ConversationListItemResponse {

    private Long id;
    private ConversationType type;
    private Instant createdAt;
    private Instant lastMessageAt;
    private List<UserSearchResponse> participants;
    private LastMessagePreview lastMessage;
    private long unreadCount;
    private GroupSummaryResponse group;

    public static ConversationListItemResponse from(
            Conversation conversation,
            Message lastMessage,
            long unreadCount,
            Group group) {
        List<UserSearchResponse> participants = conversation.getParticipants().stream()
                .map(participant -> UserSearchResponse.from(participant.getUser()))
                .toList();

        return new ConversationListItemResponse(
                conversation.getId(),
                conversation.getType(),
                conversation.getCreatedAt(),
                conversation.getLastMessageAt(),
                participants,
                lastMessage != null ? LastMessagePreview.from(lastMessage) : null,
                unreadCount,
                group != null ? GroupSummaryResponse.from(group) : null);
    }

}
