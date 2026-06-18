package rs.ac.uns.ftn.sitapp.controller;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.security.CustomUserDetails;
import rs.ac.uns.ftn.sitapp.service.FileStorageService;
import rs.ac.uns.ftn.sitapp.service.ProfilePictureAccessService;

@RestController
@RequestMapping("/api/profile-pictures")
@RequiredArgsConstructor
public class ProfilePictureController {

    private final FileStorageService fileStorageService;
    private final ProfilePictureAccessService profilePictureAccessService;

    @GetMapping("/{filename}")
    public ResponseEntity<Resource> getProfilePicture(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable String filename) throws java.io.IOException {
        profilePictureAccessService.requireAccessibleProfilePicture(userDetails.getUser(), filename);

        Path file = fileStorageService.resolveProfilePicture(filename);
        String contentType = Files.probeContentType(file);
        MediaType mediaType = contentType != null ? MediaType.parseMediaType(contentType) : MediaType.IMAGE_JPEG;

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .contentType(mediaType)
                .body(new FileSystemResource(file));
    }

}
