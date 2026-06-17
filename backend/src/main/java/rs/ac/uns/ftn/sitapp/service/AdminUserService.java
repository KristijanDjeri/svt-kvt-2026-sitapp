package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.BlockUserRequest;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.Role;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;

    @Transactional
    public AdminActionResponse blockUser(User admin, Long userId, BlockUserRequest request) {
        if (admin.getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block yourself");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block an administrator");
        }

        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User is already blocked");
        }

        user.setBlocked(true);
        user.setBlockReason(request.getReason().trim());
        user.setBlockDate(Instant.now());
        userRepository.save(user);

        return new AdminActionResponse("User blocked successfully");
    }

}
