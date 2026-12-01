package com.AcadConnect.Proj.service;

import com.AcadConnect.Proj.entity.*;
import com.AcadConnect.Proj.enums.MembershipStatus;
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
public class SubgroupDeletionService {

    private final ProjectGroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final AnnouncementRepository announcementRepository;
    private final ResourceRepository resourceRepository;
    private final SubgroupMessageRepository subgroupMessageRepository;

    @Transactional
    public boolean deleteIfEmpty(Long subgroupId) {
        ProjectGroup subgroup = groupRepository.findById(subgroupId).orElse(null);
        if (subgroup == null
                || subgroup.getParentGroup() == null
                || groupMemberRepository.existsByGroupIdAndMembershipStatus(subgroupId, MembershipStatus.ACTIVE)) {
            return false;
        }

        deleteSubgroup(subgroup);
        return true;
    }

    @Transactional
    public void deleteSubgroup(ProjectGroup subgroup) {
        Map<Long, ProjectGroup> groups = new LinkedHashMap<>();
        groups.put(subgroup.getId(), subgroup);
        collectDescendants(groups);

        Set<Long> groupIds = new LinkedHashSet<>(groups.keySet());
        deleteAnnouncements(groupIds);
        deleteResources(groupIds);
        deleteMessages(groupIds);
        deleteSubmissions(groupIds);
        detachAssignments(groupIds);
        for (Long groupId : groupIds) {
            groupMemberRepository.deleteAll(groupMemberRepository.findByGroupId(groupId));
        }

        List<ProjectGroup> roots = new ArrayList<>();
        for (ProjectGroup group : groups.values()) {
            ProjectGroup parent = group.getParentGroup();
            if (parent == null || !groups.containsKey(parent.getId())) {
                roots.add(group);
            }
        }
        groupRepository.deleteAll(roots);
    }

    private void collectDescendants(Map<Long, ProjectGroup> groups) {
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

    private void deleteAnnouncements(Set<Long> groupIds) {
        Map<Long, Announcement> announcements = new LinkedHashMap<>();
        for (Long groupId : groupIds) {
            addEntities(
                    announcements,
                    announcementRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId),
                    Announcement::getId
            );
        }
        announcementRepository.deleteAll(announcements.values());
    }

    private void deleteResources(Set<Long> groupIds) {
        Map<Long, Resource> resources = new LinkedHashMap<>();
        for (Long groupId : groupIds) {
            addEntities(resources, resourceRepository.findByMainGroupIdOrderByCreatedAtDesc(groupId), Resource::getId);
            addEntities(resources, resourceRepository.findBySubgroupIdOrderByCreatedAtDesc(groupId), Resource::getId);
        }
        resourceRepository.deleteAll(resources.values());
    }

    private void deleteMessages(Set<Long> groupIds) {
        Map<Long, SubgroupMessage> messages = new LinkedHashMap<>();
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

    private void deleteSubmissions(Set<Long> groupIds) {
        Map<Long, Submission> submissions = new LinkedHashMap<>();
        for (Long groupId : groupIds) {
            addEntities(submissions, submissionRepository.findByGroupId(groupId), Submission::getId);
        }
        submissionRepository.deleteAll(submissions.values());
    }

    private void detachAssignments(Set<Long> groupIds) {
        Map<Long, ProjectAssignment> assignments = new LinkedHashMap<>();
        for (Long groupId : groupIds) {
            addEntities(assignments, assignmentRepository.findByMainGroupId(groupId), ProjectAssignment::getId);
        }
        for (ProjectAssignment assignment : assignments.values()) {
            assignment.setMainGroup(null);
        }
        assignmentRepository.saveAll(assignments.values());
    }

    private <T> void addEntities(Map<Long, T> entities, List<T> candidates, Function<T, Long> idExtractor) {
        for (T candidate : candidates) {
            entities.putIfAbsent(idExtractor.apply(candidate), candidate);
        }
    }
}
