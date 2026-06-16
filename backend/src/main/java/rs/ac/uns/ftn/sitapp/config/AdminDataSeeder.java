package rs.ac.uns.ftn.sitapp.config;

import java.time.Instant;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.model.enums.Role;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Component
@RequiredArgsConstructor
public class AdminDataSeeder implements ApplicationRunner {

    private static final String ADMIN_USERNAME = "admin";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByUsername(ADMIN_USERNAME)) {
            return;
        }

        userRepository.save(User.builder()
                .username(ADMIN_USERNAME)
                .password(passwordEncoder.encode("admin123"))
                .firstName("Admin")
                .lastName("SitApp")
                .email("admin@sitapp.local")
                .role(Role.ADMIN)
                .registrationStatus(RegistrationStatus.APPROVED)
                .blocked(false)
                .createdAt(Instant.now())
                .build());
    }

}
