package rs.ac.uns.ftn.sitapp.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.CreateGroupRequest;
import rs.ac.uns.ftn.sitapp.dto.GroupInviteLinkResponse;
import rs.ac.uns.ftn.sitapp.dto.GroupInvitePreviewResponse;
import rs.ac.uns.ftn.sitapp.dto.GroupResponse;
import rs.ac.uns.ftn.sitapp.dto.JoinGroupInviteResponse;
import rs.ac.uns.ftn.sitapp.dto.UpdateGroupRequest;
import rs.ac.uns.ftn.sitapp.model.entity.Conversation;
import rs.ac.uns.ftn.sitapp.model.entity.ConversationParticipant;
import rs.ac.uns.ftn.sitapp.model.entity.Group;
import rs.ac.uns.ftn.sitapp.model.entity.GroupInviteLink;
import rs.ac.uns.ftn.sitapp.model.entity.GroupMember;
import rs.ac.uns.ftn.sitapp.model.entity.User;
import rs.ac.uns.ftn.sitapp.model.enums.ConversationType;
import rs.ac.uns.ftn.sitapp.model.enums.GroupMemberRole;
import rs.ac.uns.ftn.sitapp.model.enums.RegistrationStatus;
import rs.ac.uns.ftn.sitapp.repository.ConversationParticipantRepository;
import rs.ac.uns.ftn.sitapp.repository.ConversationRepository;
import rs.ac.uns.ftn.sitapp.repository.GroupInviteLinkRepository;
import rs.ac.uns.ftn.sitapp.repository.GroupMemberRepository;
import rs.ac.uns.ftn.sitapp.repository.GroupRepository;
import rs.ac.uns.ftn.sitapp.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupInviteLinkRepository groupInviteLinkRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final MessageService messageService;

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

        return toGroupResponse(group);
    }

    @Transactional
    public GroupResponse updateGroup(
            User currentUser,
            Long groupId,
            UpdateGroupRequest request,
            MultipartFile picture) {
        Group group = requireGroup(groupId);
        requireGroupAdmin(group, currentUser);

        boolean hasName = request.getName() != null;
        boolean hasDescription = request.getDescription() != null;
        boolean hasPicture = picture != null && !picture.isEmpty();

        if (!hasName && !hasDescription && !hasPicture) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nema izmena za primenu");
        }

        String oldName = group.getName();
        String oldDescription = group.getDescription();
        Conversation conversation = group.getConversation();

        if (hasName) {
            String name = request.getName().trim();
            if (name.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Naziv grupe ne sme biti prazan");
            }
            group.setName(name);
        }

        if (hasDescription) {
            group.setDescription(normalizeOptionalText(request.getDescription()));
        }

        if (hasPicture) {
            group.setPicture(fileStorageService.storeGroupPicture(picture));
        }

        groupRepository.save(group);
        publishGroupUpdateSystemMessages(
                currentUser,
                conversation,
                hasName,
                oldName,
                group.getName(),
                hasDescription,
                oldDescription,
                group.getDescription(),
                hasPicture);

        return toGroupResponse(group);
    }

    @Transactional(readOnly = true)
    public GroupResponse getGroupByConversationId(User currentUser, Long conversationId) {
        Group group = groupRepository.findByConversationId(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupa nije pronađena"));

        requireGroupMember(group, currentUser);
        return toGroupResponse(group);
    }

    @Transactional
    public GroupResponse addMember(User currentUser, Long groupId, Long userId) {
        Group group = requireGroup(groupId);
        requireGroupAdmin(group, currentUser);

        if (groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Korisnik je već član grupe");
        }

        User newMember = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Korisnik nije pronađen"));

        addApprovedMember(group, newMember);
        messageService.publishSystemMessage(
                currentUser,
                group.getConversation(),
                actorName(currentUser) + " je dodao " + actorName(newMember) + " u grupu");
        return toGroupResponse(group);
    }

    @Transactional(readOnly = true)
    public GroupInviteLinkResponse getActiveInviteLink(User currentUser, Long groupId) {
        Group group = requireGroup(groupId);
        requireGroupAdmin(group, currentUser);

        return groupInviteLinkRepository.findByGroupIdAndActiveTrue(groupId)
                .map(GroupInviteLinkResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aktivni pozivni link ne postoji"));
    }

    @Transactional
    public GroupInviteLinkResponse createInviteLink(User currentUser, Long groupId) {
        Group group = requireGroup(groupId);
        requireGroupAdmin(group, currentUser);

        groupInviteLinkRepository.findByGroupIdAndActiveTrue(groupId).ifPresent(existing -> {
            existing.setActive(false);
            groupInviteLinkRepository.save(existing);
        });

        GroupInviteLink link = groupInviteLinkRepository.save(GroupInviteLink.builder()
                .group(group)
                .token(generateInviteToken())
                .active(true)
                .build());

        return GroupInviteLinkResponse.from(link);
    }

    @Transactional
    public void revokeInviteLink(User currentUser, Long groupId) {
        Group group = requireGroup(groupId);
        requireGroupAdmin(group, currentUser);

        GroupInviteLink link = groupInviteLinkRepository.findByGroupIdAndActiveTrue(groupId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aktivni pozivni link ne postoji"));

        link.setActive(false);
        groupInviteLinkRepository.save(link);
    }

    @Transactional(readOnly = true)
    public GroupInvitePreviewResponse getInvitePreview(User currentUser, String token) {
        Group group = requireActiveInviteGroup(token);
        boolean alreadyMember = groupMemberRepository.existsByGroupIdAndUserId(group.getId(), currentUser.getId());
        long memberCount = groupMemberRepository.countByGroupId(group.getId());

        return GroupInvitePreviewResponse.from(group, memberCount, alreadyMember);
    }

    @Transactional
    public JoinGroupInviteResponse joinViaInvite(User currentUser, String token) {
        GroupInviteLink link = groupInviteLinkRepository.findByTokenAndActiveTrue(token)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pozivni link nije validan"));

        Group group = link.getGroup();

        if (groupMemberRepository.existsByGroupIdAndUserId(group.getId(), currentUser.getId())) {
            return JoinGroupInviteResponse.from(group, true);
        }

        requireAvailableUser(currentUser);
        addApprovedMember(group, currentUser);

        messageService.publishSystemMessage(
                currentUser,
                group.getConversation(),
                actorName(currentUser) + " se pridružio grupi preko pozivnog linka");

        return JoinGroupInviteResponse.from(group, false);
    }

    @Transactional
    public GroupResponse removeMember(User currentUser, Long groupId, Long targetUserId) {
        Group group = requireGroup(groupId);
        boolean leavingSelf = currentUser.getId().equals(targetUserId);

        if (leavingSelf) {
            requireGroupMember(group, currentUser);
        } else {
            requireGroupAdmin(group, currentUser);
        }

        GroupMember target = groupMemberRepository.findByGroupIdAndUserId(groupId, targetUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Član nije pronađen"));

        if (target.getRole() == GroupMemberRole.ADMIN) {
            ensureMoreThanOneAdmin(groupId);
        }

        User targetUser = target.getUser();
        groupMemberRepository.delete(target);
        conversationParticipantRepository.deleteByConversationIdAndUserId(
                group.getConversation().getId(),
                targetUserId);

        String systemContent = leavingSelf
                ? actorName(currentUser) + " je napustio grupu"
                : actorName(currentUser) + " je uklonio " + actorName(targetUser) + " iz grupe";
        messageService.publishSystemMessage(currentUser, group.getConversation(), systemContent);

        return toGroupResponse(group);
    }

    @Transactional
    public GroupResponse updateMemberRole(
            User currentUser,
            Long groupId,
            Long targetUserId,
            GroupMemberRole newRole) {
        Group group = requireGroup(groupId);
        requireGroupAdmin(group, currentUser);

        GroupMember target = groupMemberRepository.findByGroupIdAndUserId(groupId, targetUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Član nije pronađen"));

        if (target.getRole() == newRole) {
            return toGroupResponse(group);
        }

        if (target.getRole() == GroupMemberRole.ADMIN && newRole == GroupMemberRole.MEMBER) {
            ensureMoreThanOneAdmin(groupId);
        }

        target.setRole(newRole);
        groupMemberRepository.save(target);

        return toGroupResponse(group);
    }

    private Group requireGroup(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupa nije pronađena"));
    }

    private void requireGroupMember(Group group, User user) {
        if (!groupMemberRepository.existsByGroupIdAndUserId(group.getId(), user.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Grupa nije pronađena");
        }
    }

    private void requireGroupAdmin(Group group, User user) {
        if (!groupMemberRepository.existsByGroupIdAndUserIdAndRole(
                group.getId(),
                user.getId(),
                GroupMemberRole.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Samo administrator grupe može ovu akciju");
        }
    }

    private void ensureMoreThanOneAdmin(Long groupId) {
        if (groupMemberRepository.countByGroupIdAndRole(groupId, GroupMemberRole.ADMIN) <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Grupa mora imati bar jednog administratora");
        }
    }

    private GroupResponse toGroupResponse(Group group) {
        return GroupResponse.from(group, groupMemberRepository.findByGroupId(group.getId()));
    }

    private void publishGroupUpdateSystemMessages(
            User actor,
            Conversation conversation,
            boolean nameRequested,
            String oldName,
            String newName,
            boolean descriptionRequested,
            String oldDescription,
            String newDescription,
            boolean pictureChanged) {
        String actorLabel = actorName(actor);

        if (nameRequested && !Objects.equals(oldName, newName)) {
            messageService.publishSystemMessage(
                    actor,
                    conversation,
                    actorLabel + " je promenio naziv grupe u \"" + newName + "\"");
        }

        if (descriptionRequested && !Objects.equals(oldDescription, newDescription)) {
            String content = newDescription == null
                    ? actorLabel + " je uklonio opis grupe"
                    : actorLabel + " je promenio opis grupe";
            messageService.publishSystemMessage(actor, conversation, content);
        }

        if (pictureChanged) {
            messageService.publishSystemMessage(
                    actor,
                    conversation,
                    actorLabel + " je promenio sliku grupe");
        }
    }

    private String actorName(User user) {
        return user.getFirstName() + " " + user.getLastName();
    }

    private Group requireActiveInviteGroup(String token) {
        return groupInviteLinkRepository.findByTokenAndActiveTrue(token)
                .map(GroupInviteLink::getGroup)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pozivni link nije validan"));
    }

    private void addApprovedMember(Group group, User newMember) {
        requireAvailableUser(newMember);

        groupMemberRepository.save(GroupMember.builder()
                .group(group)
                .user(newMember)
                .role(GroupMemberRole.MEMBER)
                .build());

        conversationParticipantRepository.save(ConversationParticipant.builder()
                .conversation(group.getConversation())
                .user(newMember)
                .build());
    }

    private void requireAvailableUser(User user) {
        if (user.getRegistrationStatus() != RegistrationStatus.APPROVED || user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Korisnik nije dostupno");
        }
    }

    private String generateInviteToken() {
        return UUID.randomUUID().toString().replace("-", "");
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
