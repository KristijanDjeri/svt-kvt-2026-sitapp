package rs.ac.uns.ftn.sitapp.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.RegisterRequest;
import rs.ac.uns.ftn.sitapp.dto.RegisterResponse;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.model.enums.Role;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    @Transactional
    public RegisterResponse register(RegisterRequest request, MultipartFile profilePicture) {
        validateUniqueFields(request);

        String storedFilename = fileStorageService.storeProfilePicture(profilePicture);

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phone(StringUtils.hasText(request.getPhone()) ? request.getPhone() : null)
                .email(request.getEmail())
                .profilePicture(storedFilename)
                .role(Role.USER)
                .registrationStatus(RegistrationStatus.PENDING)
                .blocked(false)
                .build();

        User saved = userRepository.save(user);

        return new RegisterResponse(
                saved.getId(),
                saved.getUsername(),
                saved.getRegistrationStatus(),
                "Registration request submitted. Wait for admin approval.");
    }

    private void validateUniqueFields(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }
        if (StringUtils.hasText(request.getPhone()) && userRepository.existsByPhone(request.getPhone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone already exists");
        }
    }

}
