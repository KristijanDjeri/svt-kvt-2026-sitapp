package rs.ac.uns.ftn.sitapp.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.model.entity.Group;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.repository.ConversationParticipantRepository;
import rs.ac.uns.ftn.sitapp.repository.GroupRepository;

@Service
@RequiredArgsConstructor
public class GroupPictureAccessService {

    private final GroupRepository groupRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;

    public void requireAccessibleGroupPicture(User currentUser, String filename) {
        Group group = groupRepository.findByPicture(filename)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Slika grupe nije pronađena"));

        if (!conversationParticipantRepository.existsByConversationIdAndUserId(
                group.getConversation().getId(),
                currentUser.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Slika grupe nije pronađena");
        }
    }

}
