package rs.ac.uns.ftn.sitapp.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.model.enums.Role;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ProfilePictureAccessService {

    private final UserRepository userRepository;

    public User requireAccessibleProfilePicture(User requester, String filename) {
        User owner = userRepository.findByProfilePicture(filename)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profilna slika nije pronađena"));

        if (canViewProfilePicture(requester, owner)) {
            return owner;
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Nemate pristup ovoj profilnoj slici");
    }

    private boolean canViewProfilePicture(User requester, User owner) {
        if (requester.getId().equals(owner.getId())) {
            return true;
        }

        if (requester.getRole() == Role.ADMIN) {
            return true;
        }

        if (requester.getRegistrationStatus() != RegistrationStatus.APPROVED || requester.isBlocked()) {
            return false;
        }

        return owner.getRegistrationStatus() == RegistrationStatus.APPROVED && !owner.isBlocked();
    }

}
