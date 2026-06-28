package rs.ac.uns.ftn.sitapp.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.StarredMessageResponse;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.StarredMessageService;

@RestController
@RequestMapping("/api/starred-messages")
@RequiredArgsConstructor
public class StarredMessageController {

    private final StarredMessageService starredMessageService;

    @GetMapping
    public List<StarredMessageResponse> listStarredMessages(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return starredMessageService.listStarredMessages(userDetails.getUser());
    }

}
