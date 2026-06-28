package rs.ac.uns.ftn.sitapp.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.GroupInvitePreviewResponse;
import rs.ac.uns.ftn.sitapp.dto.JoinGroupInviteResponse;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.GroupService;

@RestController
@RequestMapping("/api/invites")
@RequiredArgsConstructor
public class GroupInviteController {

    private final GroupService groupService;

    @GetMapping("/{token}")
    public GroupInvitePreviewResponse getInvitePreview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable String token) {
        return groupService.getInvitePreview(userDetails.getUser(), token);
    }

    @PostMapping("/{token}/join")
    public JoinGroupInviteResponse joinViaInvite(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable String token) {
        return groupService.joinViaInvite(userDetails.getUser(), token);
    }

}
