package rs.ac.uns.ftn.sitapp.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.ConversationResponse;
import rs.ac.uns.ftn.sitapp.dto.StartConversationRequest;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.ConversationService;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;

    @PostMapping
    public ConversationResponse startConversation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody StartConversationRequest request) {
        return conversationService.getOrCreateDirectConversation(
                userDetails.getUser(),
                request.getParticipantId());
    }

}
