package rs.ac.uns.ftn.sitapp.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AdminActionResponse;
import rs.ac.uns.ftn.sitapp.dto.PendingRegistrationResponse;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AdminRegistrationService {

    private final UserRepository userRepository;
    private final EmailService emailService;

    public List<PendingRegistrationResponse> getPendingRegistrations() {
        return userRepository.findByRegistrationStatusOrderByCreatedAtAsc(RegistrationStatus.PENDING)
                .stream()
                .map(PendingRegistrationResponse::from)
                .toList();
    }

    @Transactional
    public AdminActionResponse approveRegistration(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));

        if (user.getRegistrationStatus() != RegistrationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registracija nije na čekanju");
        }

        user.setRegistrationStatus(RegistrationStatus.APPROVED);
        userRepository.save(user);
        emailService.sendRegistrationApproved(user);

        return new AdminActionResponse("Registracija je odobrena");
    }

    @Transactional
    public AdminActionResponse rejectRegistration(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));

        if (user.getRegistrationStatus() != RegistrationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registracija nije na čekanju");
        }

        user.setRegistrationStatus(RegistrationStatus.REJECTED);
        userRepository.save(user);
        emailService.sendRegistrationRejected(user);

        return new AdminActionResponse("Registracija je odbijena");
    }

}
