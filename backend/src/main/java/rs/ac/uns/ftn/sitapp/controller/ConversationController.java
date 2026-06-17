package rs.ac.uns.ftn.sitapp.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.ConversationListItemResponse;
import rs.ac.uns.ftn.sitapp.dto.ConversationResponse;
import rs.ac.uns.ftn.sitapp.dto.StartConversationRequest;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.ConversationService;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;

    @GetMapping
    public List<ConversationListItemResponse> listConversations(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return conversationService.listConversations(userDetails.getUser());
    }

    @PostMapping
    public ConversationResponse startConversation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody StartConversationRequest request) {
        return conversationService.getOrCreateDirectConversation(
                userDetails.getUser(),
                request.getParticipantId());
    }

}
