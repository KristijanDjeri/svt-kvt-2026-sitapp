package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.ChangePasswordRequest;
import rs.ac.uns.ftn.sitapp.dto.UpdateProfileRequest;
import rs.ac.uns.ftn.sitapp.dto.UserProfileResponse;
import rs.ac.uns.ftn.sitapp.dto.UserPublicProfileResponse;
import rs.ac.uns.ftn.sitapp.dto.UserSearchResponse;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final FileStorageService fileStorageService;
    private final UserActivityService userActivityService;

    public List<UserSearchResponse> searchUsers(User currentUser, String query, Boolean hasPhoto, Instant activeSince) {
        userActivityService.markActive(currentUser.getId());
        if (!StringUtils.hasText(query)) {
            return Collections.emptyList();
        }

        boolean requirePhoto = Boolean.TRUE.equals(hasPhoto);
        boolean filterByActiveSince = activeSince != null;
        Instant activeSinceValue = activeSince != null ? activeSince : Instant.EPOCH;

        return userRepository.searchUsers(
                        currentUser.getId(),
                        query.trim(),
                        RegistrationStatus.APPROVED,
                        requirePhoto,
                        filterByActiveSince,
                        activeSinceValue)
                .stream()
                .map(UserSearchResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(User currentUser) {
        userActivityService.markActive(currentUser.getId());
        User user = requireUser(currentUser.getId());
        return UserProfileResponse.from(user);
    }

    @Transactional(readOnly = true)
    public UserPublicProfileResponse getPublicProfile(User currentUser, Long userId) {
        userActivityService.markActive(currentUser.getId());

        if (currentUser.getId().equals(userId)) {
            return UserPublicProfileResponse.from(requireUser(userId));
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));

        if (user.getRegistrationStatus() != RegistrationStatus.APPROVED || user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen");
        }

        return UserPublicProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(
            User currentUser,
            UpdateProfileRequest request,
            MultipartFile profilePicture) {
        User user = requireUser(currentUser.getId());

        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();
        String phone = request.getPhone().trim();
        String email = request.getEmail().trim();

        if (userRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email već postoji");
        }

        if (userRepository.existsByPhoneAndIdNot(phone, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Broj telefona već postoji");
        }

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPhone(phone);
        user.setEmail(email);
        user.setAbout(normalizeOptionalText(request.getAbout()));

        String storedPicture = fileStorageService.storeProfilePictureIfPresent(profilePicture);
        if (storedPicture != null) {
            user.setProfilePicture(storedPicture);
        }

        userRepository.save(user);
        return UserProfileResponse.from(user);
    }

    @Transactional
    public AdminActionResponse changePassword(User currentUser, ChangePasswordRequest request) {
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trenutna lozinka nije ispravna");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nova lozinka mora biti različita od trenutne");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        emailService.sendPasswordChanged(user);

        return new AdminActionResponse("Lozinka je uspešno promenjena");
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

}
