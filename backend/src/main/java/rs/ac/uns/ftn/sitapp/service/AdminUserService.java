package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.BlockUserRequest;
import rs.ac.uns.ftn.sitapp.dto.BlockedUserResponse;
import rs.ac.uns.ftn.sitapp.dto.UserSearchResponse;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.model.enums.Role;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;

    public List<UserSearchResponse> listApprovedUsers() {
        return userRepository
                .findByRegistrationStatusAndBlockedFalseOrderByUsernameAsc(RegistrationStatus.APPROVED)
                .stream()
                .map(UserSearchResponse::from)
                .toList();
    }

    public List<BlockedUserResponse> listBlockedUsers() {
        return userRepository.findByBlockedTrueOrderByBlockDateDesc().stream()
                .map(BlockedUserResponse::from)
                .toList();
    }

    @Transactional
    public AdminActionResponse blockUser(User admin, Long userId, BlockUserRequest request) {
        if (admin.getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ne možete blokirati sami sebe");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));

        if (user.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ne možete blokirati administratora");
        }

        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Korisnik je već blokiran");
        }

        user.setBlocked(true);
        user.setBlockReason(request.getReason().trim());
        user.setBlockDate(Instant.now());
        userRepository.save(user);

        return new AdminActionResponse("Korisnik je uspešno blokiran");
    }

    @Transactional
    public AdminActionResponse unblockUser(User admin, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));

        if (!user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Korisnik nije blokiran");
        }

        user.setBlocked(false);
        user.setBlockReason(null);
        user.setBlockDate(null);
        userRepository.save(user);

        return new AdminActionResponse("Blokada je uklonjena");
    }

}
