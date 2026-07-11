package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.LoginRequest;
import rs.ac.uns.ftn.sitapp.dto.LoginResponse;
import rs.ac.uns.ftn.sitapp.dto.RegisterRequest;
import rs.ac.uns.ftn.sitapp.dto.RegisterResponse;
import rs.ac.uns.ftn.sitapp.dto.UserSummaryResponse;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.model.enums.Role;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;
import rs.ac.uns.ftn.sitapp.security.JwtService;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final JwtService jwtService;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Pogrešno korisničko ime ili lozinka"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Pogrešno korisničko ime ili lozinka");
        }

        if (user.getRegistrationStatus() != RegistrationStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Nalog nije odobren");
        }

        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Nalog je blokiran");
        }

        user.setLastActive(Instant.now());
        userRepository.save(user);

        String token = jwtService.generateToken(user);
        return new LoginResponse(token, UserSummaryResponse.from(user));
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request, MultipartFile profilePicture) {
        String phone = request.getPhone().trim();
        validateUniqueFields(request, phone);

        String storedFilename = fileStorageService.storeProfilePictureIfPresent(profilePicture);

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phone(phone)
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
                "Zahtev za registraciju je poslat. Sačekajte odobrenje administratora.");
    }

    private void validateUniqueFields(RegisterRequest request, String phone) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Korisničko ime već postoji");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email već postoji");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Broj telefona već postoji");
        }
    }

}
