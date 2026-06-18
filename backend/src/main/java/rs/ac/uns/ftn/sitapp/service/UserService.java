package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.ChangePasswordRequest;
import rs.ac.uns.ftn.sitapp.dto.UserSearchResponse;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public List<UserSearchResponse> searchUsers(User currentUser, String query, Boolean hasPhoto, Instant activeSince) {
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

}
