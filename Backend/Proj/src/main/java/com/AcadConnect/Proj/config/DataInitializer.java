package com.AcadConnect.Proj.config;

import com.AcadConnect.Proj.entity.*;
import com.AcadConnect.Proj.enums.*;
import com.AcadConnect.Proj.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        // 1. Roles
        if (roleRepository.count() == 0) {
            log.info("Seeding system roles...");
            roleRepository.save(Role.builder().roleName(RoleType.ADMIN).description("Platform Administrator").build());
            roleRepository.save(Role.builder().roleName(RoleType.TEACHER).description("Academic Instructor / Guide").build());
            roleRepository.save(Role.builder().roleName(RoleType.STUDENT).description("Student").build());
        }

        // 2. Departments
        Department adminDept = null;
        if (departmentRepository.count() == 0) {
            log.info("Seeding academic departments...");
            departmentRepository.save(Department.builder()
                    .departmentName("Computer Science & Engineering")
                    .departmentCode("CSE")
                    .description("Department of Computer Science and Engineering")
                    .status("ACTIVE")
                    .build());

            departmentRepository.save(Department.builder()
                    .departmentName("Information Technology")
                    .departmentCode("IT")
                    .description("Department of Information Technology")
                    .status("ACTIVE")
                    .build());

            adminDept = departmentRepository.save(Department.builder()
                    .departmentName("Central Administration")
                    .departmentCode("ADMIN")
                    .description("Central Academic Administration")
                    .status("ACTIVE")
                    .build());
        } else {
            adminDept = departmentRepository.findByDepartmentCode("ADMIN")
                    .or(() -> departmentRepository.findByDepartmentName("Central Administration"))
                    .orElse(null);
        }

        // 3. Admin user - ONLY pre-registered user
        if (!userRepository.existsByEmailIgnoreCase("admin@example.com")) {
            log.info("Provisioning default System Administrator account...");
            userRepository.save(User.builder()
                    .fullName("System Administrator")
                    .email("admin@example.com")
                    .password(passwordEncoder.encode("password123"))
                    .role(RoleType.ADMIN)
                    .department(adminDept)
                    .accountStatus(AccountStatus.ACTIVE)
                    .build());
            log.info("Admin user created: admin@example.com / password123");
        }

        log.info("AcadConnect initialization completed. Only administrators exist by default.");
    }
}
