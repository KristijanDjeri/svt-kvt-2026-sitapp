package rs.ac.uns.ftn.sitapp.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.ChangePasswordRequest;
import rs.ac.uns.ftn.sitapp.dto.UpdateProfileRequest;
import rs.ac.uns.ftn.sitapp.dto.UserProfileResponse;
import rs.ac.uns.ftn.sitapp.dto.UserPublicProfileResponse;
import rs.ac.uns.ftn.sitapp.dto.UserSearchResponse;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.UserService;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/search")
    public List<UserSearchResponse> searchUsers(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam String q,
            @RequestParam(required = false) Boolean hasPhoto,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant activeSince) {
        return userService.searchUsers(userDetails.getUser(), q, hasPhoto, activeSince);
    }

    @GetMapping("/me")
    public UserProfileResponse getProfile(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return userService.getProfile(userDetails.getUser());
    }

    @GetMapping("/{userId}/profile")
    public UserPublicProfileResponse getPublicProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long userId) {
        return userService.getPublicProfile(userDetails.getUser(), userId);
    }

    @PatchMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserProfileResponse updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute UpdateProfileRequest request,
            @RequestParam(required = false) MultipartFile profilePicture) {
        return userService.updateProfile(userDetails.getUser(), request, profilePicture);
    }

    @PatchMapping("/me/password")
    public AdminActionResponse changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {
        return userService.changePassword(userDetails.getUser(), request);
    }

}
