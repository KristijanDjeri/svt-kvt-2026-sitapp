package rs.ac.uns.ftn.sitapp.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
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
import rs.ac.uns.ftn.sitapp.dto.AddGroupMemberRequest;
import rs.ac.uns.ftn.sitapp.dto.CreateGroupRequest;
import rs.ac.uns.ftn.sitapp.dto.GroupInviteLinkResponse;
import rs.ac.uns.ftn.sitapp.dto.GroupResponse;
import rs.ac.uns.ftn.sitapp.dto.UpdateGroupMemberRoleRequest;
import rs.ac.uns.ftn.sitapp.dto.UpdateGroupRequest;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.GroupService;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse createGroup(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute CreateGroupRequest request,
            @RequestParam(required = false) MultipartFile picture) {
        return groupService.createGroup(userDetails.getUser(), request, picture);
    }

    @GetMapping("/by-conversation/{conversationId}")
    public GroupResponse getGroupByConversation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long conversationId) {
        return groupService.getGroupByConversationId(userDetails.getUser(), conversationId);
    }

    @PatchMapping(value = "/{groupId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public GroupResponse updateGroup(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long groupId,
            @Valid @ModelAttribute UpdateGroupRequest request,
            @RequestParam(required = false) MultipartFile picture) {
        return groupService.updateGroup(userDetails.getUser(), groupId, request, picture);
    }

    @PostMapping("/{groupId}/members")
    public GroupResponse addMember(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long groupId,
            @Valid @RequestBody AddGroupMemberRequest request) {
        return groupService.addMember(userDetails.getUser(), groupId, request.getUserId());
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    public GroupResponse removeMember(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long groupId,
            @PathVariable Long userId) {
        return groupService.removeMember(userDetails.getUser(), groupId, userId);
    }

    @PatchMapping("/{groupId}/members/{userId}/role")
    public GroupResponse updateMemberRole(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long groupId,
            @PathVariable Long userId,
            @Valid @RequestBody UpdateGroupMemberRoleRequest request) {
        return groupService.updateMemberRole(
                userDetails.getUser(),
                groupId,
                userId,
                request.getRole());
    }

    @GetMapping("/{groupId}/invite-link")
    public GroupInviteLinkResponse getActiveInviteLink(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long groupId) {
        return groupService.getActiveInviteLink(userDetails.getUser(), groupId);
    }

    @PostMapping("/{groupId}/invite-link")
    @ResponseStatus(HttpStatus.CREATED)
    public GroupInviteLinkResponse createInviteLink(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long groupId) {
        return groupService.createInviteLink(userDetails.getUser(), groupId);
    }

    @DeleteMapping("/{groupId}/invite-link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeInviteLink(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long groupId) {
        groupService.revokeInviteLink(userDetails.getUser(), groupId);
    }

}
