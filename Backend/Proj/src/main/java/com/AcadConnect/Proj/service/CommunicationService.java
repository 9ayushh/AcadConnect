package com.AcadConnect.Proj.service;

import com.AcadConnect.Proj.dto.request.communication.CreateAnnouncementRequest;
import com.AcadConnect.Proj.dto.request.communication.CreateResourceRequest;
import com.AcadConnect.Proj.dto.request.communication.SendMessageRequest;
import com.AcadConnect.Proj.dto.response.AnnouncementResponse;
import com.AcadConnect.Proj.dto.response.ResourceResponse;
import com.AcadConnect.Proj.dto.response.SubgroupMessageResponse;
import com.AcadConnect.Proj.entity.*;
import com.AcadConnect.Proj.enums.NotificationType;
import com.AcadConnect.Proj.enums.RoleType;
import com.AcadConnect.Proj.exception.ResourceNotFoundException;
import com.AcadConnect.Proj.exception.UnauthorizedAccessException;
import com.AcadConnect.Proj.repository.AnnouncementRepository;
import com.AcadConnect.Proj.repository.ProjectGroupRepository;
import com.AcadConnect.Proj.repository.ResourceRepository;
import com.AcadConnect.Proj.repository.SubgroupMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommunicationService {

    private final AnnouncementRepository announcementRepository;
    private final SubgroupMessageRepository subgroupMessageRepository;
    private final ResourceRepository resourceRepository;
    private final ProjectGroupRepository groupRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    // --- Announcements ---
    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAllAnnouncements() {
        return announcementRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapAnnouncement)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AnnouncementResponse getAnnouncementById(Long id) {
        Announcement ann = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with id: " + id));
        return mapAnnouncement(ann);
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAnnouncements(Long groupId) {
        if (groupId == null) {
            return getAllAnnouncements();
        }
        List<Announcement> list = announcementRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId);
        if (list.isEmpty()) {
            return getAllAnnouncements();
        }
        return list.stream().map(this::mapAnnouncement).collect(Collectors.toList());
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(Long groupId, CreateAnnouncementRequest request, User author) {
        if (author.getRole() != RoleType.TEACHER && author.getRole() != RoleType.ADMIN) {
            throw new UnauthorizedAccessException("Only teachers or administrators can post group announcements");
        }

        ProjectGroup group = null;
        if (groupId != null) {
            group = groupRepository.findById(groupId).orElse(null);
        }
        if (group == null) {
            group = groupRepository.findAll().stream().findFirst().orElse(null);
        }

        Announcement ann = Announcement.builder()
                .mainGroup(group)
                .title(request.getTitle())
                .content(request.getContent())
                .author(author)
                .build();

        ann = announcementRepository.save(ann);

        // Notify group members or all students
        if (group != null && group.getMembers() != null) {
            for (GroupMember m : group.getMembers()) {
                if (!m.getStudent().getId().equals(author.getId())) {
                    notificationService.createNotification(
                            m.getStudent(),
                            "New Announcement: " + ann.getTitle(),
                            ann.getContent(),
                            NotificationType.ANNOUNCEMENT,
                            "/student/announcements",
                            "ANNOUNCEMENT",
                            ann.getId()
                    );
                }
            }
        }

        auditLogService.logAction(author, "CREATE_ANNOUNCEMENT", "ANNOUNCEMENT", ann.getId(), "Announcement: " + ann.getTitle());
        return mapAnnouncement(ann);
    }

    // --- Messages ---
    @Transactional(readOnly = true)
    public List<SubgroupMessageResponse> getMessages(Long groupId, User user) {
        if (groupId == null) return Collections.emptyList();
        List<SubgroupMessage> list = subgroupMessageRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId);
        if (user.getRole() == RoleType.STUDENT) {
            list = list.stream().filter(m -> {
                if (m.getSubgroup() == null) return true;
                return m.getSubgroup().getMembers().stream().anyMatch(gm -> gm.getStudent().getId().equals(user.getId()));
            }).collect(Collectors.toList());
        }
        return list.stream().map(this::mapMessage).collect(Collectors.toList());
    }

    @Transactional
    public SubgroupMessageResponse sendMessage(Long groupId, SendMessageRequest request, User sender) {
        ProjectGroup group = groupId != null ? groupRepository.findById(groupId).orElse(null) : null;
        if (group == null) {
            group = groupRepository.findAll().stream().findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Group not found"));
        }

        ProjectGroup subgroup = null;
        if (request.getSubgroupId() != null && !request.getSubgroupId().isBlank()) {
            try {
                Long subId = Long.parseLong(request.getSubgroupId().replace("subgroup-", ""));
                subgroup = groupRepository.findById(subId).orElse(null);
            } catch (Exception ignored) {}
        }

        SubgroupMessage msg = SubgroupMessage.builder()
                .mainGroup(group)
                .subgroup(subgroup)
                .subgroupName(subgroup != null ? subgroup.getGroupName() : request.getSubgroupName())
                .sender(sender)
                .content(request.getContent())
                .build();

        return mapMessage(subgroupMessageRepository.save(msg));
    }

    // --- Resources ---
    @Transactional(readOnly = true)
    public List<ResourceResponse> getResources(Long groupId) {
        if (groupId == null) {
            return resourceRepository.findAll().stream().map(this::mapResource).collect(Collectors.toList());
        }
        return resourceRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId).stream()
                .map(this::mapResource)
                .collect(Collectors.toList());
    }

    @Transactional
    public ResourceResponse createResource(Long groupId, CreateResourceRequest request, User user) {
        ProjectGroup group = groupId != null ? groupRepository.findById(groupId).orElse(null) : null;
        if (group == null) {
            group = groupRepository.findAll().stream().findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Group not found"));
        }

        ProjectGroup subgroup = null;
        if (request.getSubgroupId() != null && !request.getSubgroupId().isBlank()) {
            try {
                Long subId = Long.parseLong(request.getSubgroupId().replace("subgroup-", ""));
                subgroup = groupRepository.findById(subId).orElse(null);
            } catch (Exception ignored) {}
        }

        Resource res = Resource.builder()
                .mainGroup(group)
                .subgroup(subgroup)
                .title(request.getTitle())
                .description(request.getDescription())
                .type(request.getType())
                .url(request.getUrl())
                .sharedBy(user)
                .build();

        return mapResource(resourceRepository.save(res));
    }

    @Transactional
    public void deleteResource(Long id, User user) {
        Resource res = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with id: " + id));
        resourceRepository.delete(res);
        auditLogService.logAction(user, "DELETE_RESOURCE", "RESOURCE", id, "Resource removed");
    }

    private AnnouncementResponse mapAnnouncement(Announcement a) {
        return AnnouncementResponse.builder()
                .id(String.valueOf(a.getId()))
                .mainGroupId(a.getMainGroup() != null ? String.valueOf(a.getMainGroup().getId()) : null)
                .title(a.getTitle())
                .content(a.getContent())
                .authorId(a.getAuthor() != null ? String.valueOf(a.getAuthor().getId()) : null)
                .authorName(a.getAuthor() != null ? a.getAuthor().getFullName() : "Course Faculty")
                .createdAt(a.getCreatedAt() != null ? a.getCreatedAt().format(DateTimeFormatter.ISO_DATE_TIME) : null)
                .build();
    }

    private SubgroupMessageResponse mapMessage(SubgroupMessage m) {
        return SubgroupMessageResponse.builder()
                .id(String.valueOf(m.getId()))
                .mainGroupId(m.getMainGroup() != null ? String.valueOf(m.getMainGroup().getId()) : null)
                .subgroupId(m.getSubgroup() != null ? String.valueOf(m.getSubgroup().getId()) : null)
                .subgroupName(m.getSubgroupName())
                .senderId(m.getSender() != null ? String.valueOf(m.getSender().getId()) : null)
                .senderName(m.getSender() != null ? m.getSender().getFullName() : "User")
                .content(m.getContent())
                .createdAt(m.getCreatedAt() != null ? m.getCreatedAt().format(DateTimeFormatter.ISO_DATE_TIME) : null)
                .build();
    }

    private ResourceResponse mapResource(Resource r) {
        return ResourceResponse.builder()
                .id(String.valueOf(r.getId()))
                .mainGroupId(r.getMainGroup() != null ? String.valueOf(r.getMainGroup().getId()) : null)
                .subgroupId(r.getSubgroup() != null ? String.valueOf(r.getSubgroup().getId()) : null)
                .title(r.getTitle())
                .description(r.getDescription())
                .type(r.getType())
                .url(r.getUrl())
                .sharedById(r.getSharedBy() != null ? String.valueOf(r.getSharedBy().getId()) : null)
                .sharedByName(r.getSharedBy() != null ? r.getSharedBy().getFullName() : "Instructor")
                .createdAt(r.getCreatedAt() != null ? r.getCreatedAt().format(DateTimeFormatter.ISO_DATE_TIME) : null)
                .build();
    }
}
