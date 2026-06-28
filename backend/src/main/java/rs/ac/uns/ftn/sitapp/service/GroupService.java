package rs.ac.uns.ftn.sitapp.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.CreateGroupRequest;
import rs.ac.uns.ftn.sitapp.dto.GroupResponse;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.ConversationParticipant;
import rs.ac.uns.ftn.sitapp.model.entity.Group;
import rs.ac.uns.ftn.sitapp.model.entity.GroupMember;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.ConversationType;
import rs.ac.uns.ftn.sitapp.model.enums.GroupMemberRole;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.ConversationRepository;
import rs.ac.uns.ftn.sitapp.repository.GroupMemberRepository;
import rs.ac.uns.ftn.sitapp.repository.GroupRepository;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public GroupResponse createGroup(User currentUser, CreateGroupRequest request, MultipartFile picture) {
        String name = request.getName().trim();
        String description = normalizeOptionalText(request.getDescription());
        Set<Long> memberIds = new LinkedHashSet<>(
                request.getMemberIds() != null ? request.getMemberIds() : List.of());
        memberIds.remove(currentUser.getId());

        List<User> members = resolveApprovedMembers(memberIds);
        String pictureFilename = fileStorageService.storeGroupPicture(picture);

        Conversation conversation = Conversation.builder()
                .type(ConversationType.GROUP)
                .build();

        List<User> participants = new ArrayList<>();
        participants.add(currentUser);
        participants.addAll(members);

        for (User participant : participants) {
            conversation.getParticipants().add(ConversationParticipant.builder()
                    .conversation(conversation)
                    .user(participant)
                    .build());
        }

        conversationRepository.save(conversation);

        Group group = Group.builder()
                .name(name)
                .description(description)
                .picture(pictureFilename)
                .conversation(conversation)
                .createdBy(currentUser)
                .build();
        groupRepository.save(group);

        groupMemberRepository.save(GroupMember.builder()
                .group(group)
                .user(currentUser)
                .role(GroupMemberRole.ADMIN)
                .build());

        for (User member : members) {
            groupMemberRepository.save(GroupMember.builder()
                    .group(group)
                    .user(member)
                    .role(GroupMemberRole.MEMBER)
                    .build());
        }

        return GroupResponse.from(group, groupMemberRepository.findByGroupId(group.getId()));
    }

    private List<User> resolveApprovedMembers(Set<Long> memberIds) {
        if (memberIds.isEmpty()) {
            return List.of();
        }

        List<User> members = userRepository.findAllById(memberIds);
        if (members.size() != memberIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jedan ili više članova nije pronađeno");
        }

        for (User member : members) {
            if (member.getRegistrationStatus() != RegistrationStatus.APPROVED || member.isBlocked()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jedan ili više članova nije dostupno");
            }
        }

        return members;
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

}
