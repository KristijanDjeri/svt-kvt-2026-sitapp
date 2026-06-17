package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.enums.ConversationType;

@Getter
@AllArgsConstructor
public class ConversationResponse {

    private Long id;
    private ConversationType type;
    private Instant createdAt;
    private List<UserSearchResponse> participants;

    public static ConversationResponse from(Conversation conversation) {
        List<UserSearchResponse> participants = conversation.getParticipants().stream()
                .map(participant -> UserSearchResponse.from(participant.getUser()))
                .toList();

        return new ConversationResponse(
                conversation.getId(),
                conversation.getType(),
                conversation.getCreatedAt(),
                participants);
    }

}
