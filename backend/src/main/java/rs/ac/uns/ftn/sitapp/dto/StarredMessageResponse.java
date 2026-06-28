package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.entity.StarredMessage;
import rs.ac.uns.ftn.sitapp.model.enums.MessageType;

@Getter
@AllArgsConstructor
public class StarredMessageResponse {

    private Long messageId;
    private Long conversationId;
    private UserSearchResponse sender;
    private String content;
    private MessageType type;
    private Instant messageCreatedAt;
    private Instant starredAt;

    public static StarredMessageResponse from(StarredMessage starredMessage) {
        var message = starredMessage.getMessage();
        return new StarredMessageResponse(
                message.getId(),
                message.getConversation().getId(),
                UserSearchResponse.from(message.getSender()),
                message.getContent(),
                message.getType(),
                message.getCreatedAt(),
                starredMessage.getStarredAt());
    }

}
