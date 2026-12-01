package com.AcadConnect.Proj;

import com.AcadConnect.Proj.dto.request.group.CreateSubgroupRequest;
import com.AcadConnect.Proj.dto.response.SubgroupResponse;
import com.AcadConnect.Proj.entity.GroupMember;
import com.AcadConnect.Proj.entity.ProjectGroup;
import com.AcadConnect.Proj.entity.Resource;
import com.AcadConnect.Proj.entity.SubgroupMessage;
import com.AcadConnect.Proj.entity.Submission;
import com.AcadConnect.Proj.entity.User;
import com.AcadConnect.Proj.enums.RoleType;
import com.AcadConnect.Proj.exception.BusinessRuleException;
import com.AcadConnect.Proj.repository.GroupMemberRepository;
import com.AcadConnect.Proj.repository.ProjectGroupRepository;
import com.AcadConnect.Proj.repository.ResourceRepository;
import com.AcadConnect.Proj.repository.SubgroupMessageRepository;
import com.AcadConnect.Proj.repository.SubmissionRepository;
import com.AcadConnect.Proj.repository.UserRepository;
import com.AcadConnect.Proj.service.GroupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:group_lifecycle_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
class GroupLifecycleIntegrationTest {

    @Autowired
    private GroupService groupService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectGroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private ResourceRepository resourceRepository;

    @Autowired
    private SubgroupMessageRepository subgroupMessageRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Test
    @Transactional
    void leaderMustDeleteExistingSubgroupBeforeCreatingAnother() {
        User admin = userRepository.findByRole(RoleType.ADMIN).get(0);
        User student = createStudent("single-subgroup@example.com");
        ProjectGroup mainGroup = createMainGroup(admin, "LIFECYCLE-MAIN-1");
        groupMemberRepository.saveAndFlush(GroupMember.builder()
                .group(mainGroup)
                .student(student)
                .build());

        SubgroupResponse existing = groupService.createSubgroup(
                mainGroup.getId(),
                CreateSubgroupRequest.builder().name("First subgroup").build(),
                student
        );
        Long existingId = Long.valueOf(existing.getId());
        ProjectGroup subgroup = groupRepository.findById(existingId).orElseThrow();
        Resource resource = resourceRepository.saveAndFlush(Resource.builder()
                .mainGroup(mainGroup)
                .subgroup(subgroup)
                .title("Subgroup resource")
                .url("https://example.test/resource")
                .sharedBy(student)
                .build());
        SubgroupMessage message = subgroupMessageRepository.saveAndFlush(SubgroupMessage.builder()
                .mainGroup(mainGroup)
                .subgroup(subgroup)
                .sender(student)
                .content("Subgroup message")
                .build());
        Submission submission = submissionRepository.saveAndFlush(Submission.builder()
                .group(subgroup)
                .submittedBy(student)
                .build());

        assertThrows(BusinessRuleException.class, () -> groupService.createSubgroup(
                mainGroup.getId(),
                CreateSubgroupRequest.builder().name("Second subgroup").build(),
                student
        ));

        groupService.deleteSubgroup(existingId, student);
        assertFalse(groupRepository.existsById(existingId));
        assertFalse(resourceRepository.existsById(resource.getId()));
        assertFalse(subgroupMessageRepository.existsById(message.getId()));
        assertFalse(submissionRepository.existsById(submission.getId()));

        SubgroupResponse replacement = groupService.createSubgroup(
                mainGroup.getId(),
                CreateSubgroupRequest.builder().name("Replacement subgroup").build(),
                student
        );
        assertNotEquals(existing.getId(), replacement.getId());
    }

    @Test
    @Transactional
    void leavingMainGroupDeletesSubgroupWhenItHasNoMembersLeft() {
        User admin = userRepository.findByRole(RoleType.ADMIN).get(0);
        User student = createStudent("empty-subgroup@example.com");
        ProjectGroup mainGroup = createMainGroup(admin, "LIFECYCLE-MAIN-2");
        ProjectGroup subgroup = groupRepository.saveAndFlush(ProjectGroup.builder()
                .groupName("Only member subgroup")
                .groupCode("LIFECYCLE-SUB-2")
                .parentGroup(mainGroup)
                .leaderStudent(student)
                .createdBy(student)
                .build());
        groupMemberRepository.save(GroupMember.builder().group(mainGroup).student(student).build());
        groupMemberRepository.saveAndFlush(GroupMember.builder().group(subgroup).student(student).build());

        groupService.leaveGroup(mainGroup.getId(), student);

        assertFalse(groupRepository.existsById(subgroup.getId()));
        assertTrue(groupRepository.existsById(mainGroup.getId()));
    }

    private User createStudent(String email) {
        return userRepository.saveAndFlush(User.builder()
                .fullName("Lifecycle Test Student")
                .email(email)
                .password("test-password")
                .role(RoleType.STUDENT)
                .build());
    }

    private ProjectGroup createMainGroup(User admin, String code) {
        return groupRepository.saveAndFlush(ProjectGroup.builder()
                .groupName("Lifecycle Test Main Group")
                .groupCode(code)
                .teacher(admin)
                .createdBy(admin)
                .build());
    }
}
