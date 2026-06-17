package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.UserSearchResponse;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public List<UserSearchResponse> searchUsers(User currentUser, String query, Boolean hasPhoto, Instant activeSince) {
        if (!StringUtils.hasText(query)) {
            return Collections.emptyList();
        }

        boolean requirePhoto = Boolean.TRUE.equals(hasPhoto);

        return userRepository.searchUsers(
                        currentUser.getId(),
                        query.trim(),
                        RegistrationStatus.APPROVED,
                        requirePhoto,
                        activeSince)
                .stream()
                .map(UserSearchResponse::from)
                .toList();
    }

}
