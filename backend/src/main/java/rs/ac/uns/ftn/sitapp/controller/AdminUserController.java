package rs.ac.uns.ftn.sitapp.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.BlockUserRequest;
import rs.ac.uns.ftn.sitapp.dto.BlockedUserResponse;
import rs.ac.uns.ftn.sitapp.dto.UserSearchResponse;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.AdminUserService;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public List<UserSearchResponse> listUsers() {
        return adminUserService.listApprovedUsers();
    }

    @GetMapping("/blocked")
    public List<BlockedUserResponse> listBlockedUsers() {
        return adminUserService.listBlockedUsers();
    }

    @PostMapping("/{id}/block")
    public AdminActionResponse blockUser(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody BlockUserRequest request) {
        return adminUserService.blockUser(userDetails.getUser(), id, request);
    }

    @PostMapping("/{id}/unblock")
    public AdminActionResponse unblockUser(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id) {
        return adminUserService.unblockUser(userDetails.getUser(), id);
    }

}
