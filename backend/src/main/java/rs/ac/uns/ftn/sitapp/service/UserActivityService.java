package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserActivityService {

    private final UserRepository userRepository;

    // Separate writable tx — callers like getMessages are often @Transactional(readOnly = true).
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markActive(Long userId) {
        if (userId == null) {
            return;
        }

        userRepository.updateLastActive(userId, Instant.now());
    }

}
