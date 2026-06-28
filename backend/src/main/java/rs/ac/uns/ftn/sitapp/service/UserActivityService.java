package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserActivityService {

    private final UserRepository userRepository;

    @Transactional
    public void markActive(Long userId) {
        if (userId == null) {
            return;
        }

        userRepository.updateLastActive(userId, Instant.now());
    }

}
