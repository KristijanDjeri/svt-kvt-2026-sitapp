package rs.ac.uns.ftn.sitapp.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.MessageReactionRequest;
import rs.ac.uns.ftn.sitapp.dto.MessageResponse;
import rs.ac.uns.ftn.sitapp.dto.SendMessageRequest;
import rs.ac.uns.ftn.sitapp.dto.UpdateMessageStatusRequest;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.MessageService;
import rs.ac.uns.ftn.sitapp.service.StarredMessageService;

@RestController
@RequestMapping("/api/conversations/{conversationId}/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final StarredMessageService starredMessageService;

    @GetMapping
    public List<MessageResponse> getMessages(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @RequestParam(required = false) Long afterId,
            @RequestParam(required = false) String q) {
        return messageService.getMessages(userDetails.getUser(), conversationId, afterId, q);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse sendMessage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request) {
        return messageService.sendMessage(userDetails.getUser(), conversationId, request);
    }

    @PostMapping("/voice")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse sendVoiceMessage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @RequestParam MultipartFile audio,
            @RequestParam int durationSeconds,
            @RequestParam(required = false) Long replyToId) {
        return messageService.sendVoiceMessage(
                userDetails.getUser(),
                conversationId,
                audio,
                durationSeconds,
                replyToId);
    }

    @DeleteMapping("/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMessage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @PathVariable Long messageId) {
        messageService.deleteMessage(userDetails.getUser(), conversationId, messageId);
    }

    @PatchMapping("/{messageId}/status")
    public MessageResponse updateMessageStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @PathVariable Long messageId,
            @Valid @RequestBody UpdateMessageStatusRequest request) {
        return messageService.updateMessageStatus(
                userDetails.getUser(),
                conversationId,
                messageId,
                request);
    }

    @PostMapping("/{messageId}/reactions")
    public MessageResponse addReaction(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @PathVariable Long messageId,
            @Valid @RequestBody MessageReactionRequest request) {
        return messageService.addReaction(
                userDetails.getUser(),
                conversationId,
                messageId,
                request.getEmoji());
    }

    @DeleteMapping("/{messageId}/reactions")
    public MessageResponse removeReaction(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @PathVariable Long messageId,
            @RequestParam String emoji) {
        return messageService.removeReaction(
                userDetails.getUser(),
                conversationId,
                messageId,
                emoji);
    }

    @PostMapping("/{messageId}/star")
    public MessageResponse starMessage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @PathVariable Long messageId) {
        var message = starredMessageService.starMessage(userDetails.getUser(), conversationId, messageId);
        return messageService.toMessageResponse(message, userDetails.getUser().getId());
    }

    @DeleteMapping("/{messageId}/star")
    public MessageResponse unstarMessage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId,
            @PathVariable Long messageId) {
        var message = starredMessageService.unstarMessage(userDetails.getUser(), conversationId, messageId);
        return messageService.toMessageResponse(message, userDetails.getUser().getId());
    }

}
