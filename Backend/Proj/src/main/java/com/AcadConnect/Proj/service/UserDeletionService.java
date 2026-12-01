package com.AcadConnect.Proj.service;

import com.AcadConnect.Proj.entity.*;
import com.AcadConnect.Proj.enums.RoleType;
import com.AcadConnect.Proj.exception.BusinessRuleException;
import com.AcadConnect.Proj.exception.ResourceNotFoundException;
import com.AcadConnect.Proj.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class UserDeletionService {

    private final UserRepository userRepository;
    private final ProjectGroupRepository groupRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final AnnouncementRepository announcementRepository;
    private final ResourceRepository resourceRepository;
    private final SubgroupMessageRepository subgroupMessageRepository;
    private final ProjectDocumentRepository projectDocumentRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;
    private final SubgroupDeletionService subgroupDeletionService;

    @Transactional
    public void deleteUser(Long userId, Long adminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        if (user.getRole() == RoleType.ADMIN) {
            throw new BusinessRuleException("Administrator accounts cannot be removed here");
        }
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Administrator account not found"));

        Map<Long, ProjectGroup> groups = collectGroupsLinkedToUser(userId);
        Map<Long, ProjectAssignment> assignments = collectAssignmentsForTeacher(userId);
        for (ProjectAssignment assignment : assignments.values()) {
            addEntities(groups, groupRepository.findByAssignmentId(assignment.getId()), ProjectGroup::getId);
        }
        collectDescendantGroups(groups);

        Set<Long> groupIds = new LinkedHashSet<>(groups.keySet());
        Set<Long> assignmentIds = new LinkedHashSet<>(assignments.keySet());
        List<Long> memberSubgroupIds = groupRepository.findSubgroupsByStudentId(userId).stream()
                .map(ProjectGroup::getId)
                .filter(id -> !groupIds.contains(id))
                .toList();

        deleteGroupAnnouncements(userId, groupIds);
        deleteGroupResources(userId, groupIds);
        deleteGroupMessages(userId, groupIds);
        deleteSubmissions(userId, groupIds, assignmentIds);
        detachAssignmentsFromGroups(groupIds);
        deleteGroupTrees(groups);

        groupMemberRepository.deleteAll(groupMemberRepository.findByStudentId(userId));
        for (Long subgroupId : memberSubgroupIds) {
            subgroupDeletionService.deleteIfEmpty(subgroupId);
        }
        projectDocumentRepository.deleteAll(projectDocumentRepository.findByUploadedById(userId));
        reviewRepository.deleteAll(reviewRepository.findByReviewerId(userId));
        notificationRepository.deleteAll(notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId));
        Map<Long, AuditLog> auditLogs = new LinkedHashMap<>();
        addEntities(auditLogs, auditLogRepository.findByActorIdOrderByCreatedAtDesc(userId), AuditLog::getId);
        addEntities(auditLogs, auditLogRepository.findByEntityTypeAndEntityId("USER", userId), AuditLog::getId);
        auditLogRepository.deleteAll(auditLogs.values());
        assignmentRepository.deleteAll(assignments.values());

        userRepository.delete(user);
        auditLogService.logAction(
                admin,
                "DELETE_USER",
                "USER",
                null,
                "User account and linked records permanently deleted"
        );
    }

    private Map<Long, ProjectGroup> collectGroupsLinkedToUser(Long userId) {
        Map<Long, ProjectGroup> groups = new LinkedHashMap<>();
        addEntities(groups, groupRepository.findGroupsLinkedToUser(userId), ProjectGroup::getId);
        return groups;
    }

    private Map<Long, ProjectAssignment> collectAssignmentsForTeacher(Long userId) {
        Map<Long, ProjectAssignment> assignments = new LinkedHashMap<>();
        addEntities(assignments, assignmentRepository.findByTeacherId(userId), ProjectAssignment::getId);
        return assignments;
    }

    private void collectDescendantGroups(Map<Long, ProjectGroup> groups) {
        Deque<ProjectGroup> pending = new ArrayDeque<>(groups.values());
        while (!pending.isEmpty()) {
            ProjectGroup group = pending.removeFirst();
            for (ProjectGroup child : groupRepository.findByParentGroupId(group.getId())) {
                if (!groups.containsKey(child.getId())) {
                    groups.put(child.getId(), child);
                    pending.addLast(child);
                }
            }
        }
    }

    private void deleteGroupAnnouncements(Long userId, Set<Long> groupIds) {
        Map<Long, Announcement> announcements = new LinkedHashMap<>();
        addEntities(announcements, announcementRepository.findByAuthorId(userId), Announcement::getId);
        for (Long groupId : groupIds) {
            addEntities(
                    announcements,
                    announcementRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId),
                    Announcement::getId
            );
        }
        announcementRepository.deleteAll(announcements.values());
    }

    private void deleteGroupResources(Long userId, Set<Long> groupIds) {
        Map<Long, Resource> resources = new LinkedHashMap<>();
        addEntities(resources, resourceRepository.findBySharedById(userId), Resource::getId);
        for (Long groupId : groupIds) {
            addEntities(resources, resourceRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId), Resource::getId);
            addEntities(resources, resourceRepository.findBySubgroupIdOrderByCreatedAtDesc(groupId), Resource::getId);
        }
        resourceRepository.deleteAll(resources.values());
    }

    private void deleteGroupMessages(Long userId, Set<Long> groupIds) {
        Map<Long, SubgroupMessage> messages = new LinkedHashMap<>();
        addEntities(messages, subgroupMessageRepository.findBySenderId(userId), SubgroupMessage::getId);
        for (Long groupId : groupIds) {
            addEntities(
                    messages,
                    subgroupMessageRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId),
                    SubgroupMessage::getId
            );
            addEntities(
                    messages,
                    subgroupMessageRepository.findBySubgroupIdOrderByCreatedAtDesc(groupId),
                    SubgroupMessage::getId
            );
        }
        subgroupMessageRepository.deleteAll(messages.values());
    }

    private void deleteSubmissions(Long userId, Set<Long> groupIds, Set<Long> assignmentIds) {
        Map<Long, Submission> submissions = new LinkedHashMap<>();
        addEntities(submissions, submissionRepository.findBySubmittedById(userId), Submission::getId);
        for (Long groupId : groupIds) {
            addEntities(submissions, submissionRepository.findByGroupId(groupId), Submission::getId);
        }
        for (Long assignmentId : assignmentIds) {
            addEntities(submissions, submissionRepository.findByAssignmentId(assignmentId), Submission::getId);
        }
        submissionRepository.deleteAll(submissions.values());
    }

    private void detachAssignmentsFromGroups(Set<Long> groupIds) {
        Map<Long, ProjectAssignment> assignments = new LinkedHashMap<>();
        for (Long groupId : groupIds) {
            addEntities(assignments, assignmentRepository.findByMainGroupId(groupId), ProjectAssignment::getId);
        }
        for (ProjectAssignment assignment : assignments.values()) {
            assignment.setMainGroup(null);
        }
        assignmentRepository.saveAll(assignments.values());
    }

    private void deleteGroupTrees(Map<Long, ProjectGroup> groups) {
        List<ProjectGroup> roots = new ArrayList<>();
        for (ProjectGroup group : groups.values()) {
            ProjectGroup parent = group.getParentGroup();
            if (parent == null || !groups.containsKey(parent.getId())) {
                roots.add(group);
            }
        }
        groupRepository.deleteAll(roots);
    }

    private <T> void addEntities(
            Map<Long, T> entities,
            List<T> candidates,
            Function<T, Long> idExtractor
    ) {
        for (T candidate : candidates) {
            entities.putIfAbsent(idExtractor.apply(candidate), candidate);
        }
    }
}
