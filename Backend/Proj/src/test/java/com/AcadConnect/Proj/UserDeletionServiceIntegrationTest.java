package com.AcadConnect.Proj;

import com.AcadConnect.Proj.entity.Announcement;
import com.AcadConnect.Proj.entity.GroupMember;
import com.AcadConnect.Proj.entity.Project;
import com.AcadConnect.Proj.entity.ProjectGroup;
import com.AcadConnect.Proj.entity.Submission;
import com.AcadConnect.Proj.entity.User;
import com.AcadConnect.Proj.enums.RoleType;
import com.AcadConnect.Proj.repository.AnnouncementRepository;
import com.AcadConnect.Proj.repository.GroupMemberRepository;
import com.AcadConnect.Proj.repository.ProjectGroupRepository;
import com.AcadConnect.Proj.repository.ProjectRepository;
import com.AcadConnect.Proj.repository.SubmissionRepository;
import com.AcadConnect.Proj.repository.UserRepository;
import com.AcadConnect.Proj.service.UserDeletionService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_deletion_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
class UserDeletionServiceIntegrationTest {

    @Autowired
    private UserDeletionService userDeletionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectGroupRepository groupRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @Transactional
    void deletesUserAndOwnedSubgroupHistoryButKeepsMainGroup() {
        User admin = userRepository.findByRole(RoleType.ADMIN).get(0);
        User student = userRepository.saveAndFlush(User.builder()
                .fullName("Deletion Test Student")
                .email("deletion-test-student@example.com")
                .password("test-password")
                .role(RoleType.STUDENT)
                .build());

        ProjectGroup mainGroup = groupRepository.saveAndFlush(ProjectGroup.builder()
                .groupName("Deletion Test Main Group")
                .groupCode("DELETE-TEST-MAIN")
                .teacher(admin)
                .createdBy(admin)
                .build());
        ProjectGroup subgroup = groupRepository.saveAndFlush(ProjectGroup.builder()
                .groupName("Deletion Test Subgroup")
                .groupCode("DELETE-TEST-SUBGROUP")
                .parentGroup(mainGroup)
                .leaderStudent(student)
                .createdBy(student)
                .build());
        groupMemberRepository.save(GroupMember.builder().group(mainGroup).student(student).build());
        groupMemberRepository.saveAndFlush(GroupMember.builder().group(subgroup).student(student).build());
        announcementRepository.saveAndFlush(Announcement.builder()
                .mainGroup(mainGroup)
                .title("Student announcement")
                .content("This should be removed")
                .author(student)
                .build());
        Project project = projectRepository.saveAndFlush(Project.builder()
                .group(subgroup)
                .title("Student project")
                .build());
        Submission submission = submissionRepository.saveAndFlush(Submission.builder()
                .project(project)
                .group(subgroup)
                .submittedBy(student)
                .build());
        Long studentId = student.getId();
        Long mainGroupId = mainGroup.getId();
        Long subgroupId = subgroup.getId();
        Long submissionId = submission.getId();
        Long adminId = admin.getId();

        entityManager.clear();
        userDeletionService.deleteUser(studentId, adminId);

        assertFalse(userRepository.existsById(studentId));
        assertTrue(groupRepository.existsById(mainGroupId));
        assertFalse(groupRepository.existsById(subgroupId));
        assertTrue(groupMemberRepository.findByStudentId(studentId).isEmpty());
        assertTrue(announcementRepository.findByAuthorId(studentId).isEmpty());
        assertTrue(projectRepository.findByGroupId(subgroupId).isEmpty());
        assertFalse(submissionRepository.existsById(submissionId));
    }
}
