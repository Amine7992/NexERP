package com.nexerp.hr;

import com.nexerp.common.exception.ApiException;
import com.nexerp.hr.domain.Employee;
import com.nexerp.hr.domain.EmployeeStatus;
import com.nexerp.hr.service.DepartmentService;
import com.nexerp.hr.service.EmployeeService;
import com.nexerp.hr.service.PositionService;
import com.nexerp.users.domain.User;
import com.nexerp.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises employee number generation, the soft-delete lifecycle, and the
 * one-employee-per-user-account invariant that self-service attendance
 * depends on.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EmployeeServiceTest {

    @Autowired
    private EmployeeService employeeService;
    @Autowired
    private DepartmentService departmentService;
    @Autowired
    private PositionService positionService;
    @Autowired
    private UserRepository userRepository;

    private UUID departmentId;
    private UUID positionId;

    @BeforeEach
    void seed() {
        departmentId = departmentService.create("Engineering-" + UUID.randomUUID(), "Builds the product").getId();
        positionId = positionService.create("Software Engineer-" + UUID.randomUUID(), departmentId, null).getId();
    }

    private Employee createEmployee() {
        return employeeService.create("Ada", "Lovelace", "ada@example.com", null, departmentId, positionId,
                LocalDate.of(2024, 1, 15));
    }

    @Test
    void create_generatesEmployeeNumberAndDefaultsToActive() {
        Employee employee = createEmployee();

        assertThat(employee.getEmployeeNumber()).startsWith("EMP-");
        assertThat(employee.getStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(employee.getDepartment().getId()).isEqualTo(departmentId);
        assertThat(employee.getPosition().getId()).isEqualTo(positionId);
    }

    @Test
    void update_changesFieldsAndStatus() {
        Employee employee = createEmployee();

        Employee updated = employeeService.update(employee.getId(), "Ada", "King", "ada.king@example.com", null,
                departmentId, positionId, EmployeeStatus.TERMINATED, LocalDate.of(2025, 6, 1));

        assertThat(updated.getLastName()).isEqualTo("King");
        assertThat(updated.getStatus()).isEqualTo(EmployeeStatus.TERMINATED);
        assertThat(updated.getTerminationDate()).isEqualTo(LocalDate.of(2025, 6, 1));
    }

    @Test
    void delete_softDeletesEmployee() {
        Employee employee = createEmployee();

        employeeService.delete(employee.getId());

        assertThatThrownBy(() -> employeeService.get(employee.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void assignUser_linksEmployeeToUser_andGetByUserId_resolvesIt() {
        Employee employee = createEmployee();
        User user = userRepository.save(new User("ada-" + UUID.randomUUID() + "@example.com", "hash", "Ada", "Lovelace"));

        employeeService.assignUser(employee.getId(), user.getId());

        Employee resolved = employeeService.getByUserId(user.getId());
        assertThat(resolved.getId()).isEqualTo(employee.getId());
    }

    @Test
    void assignUser_alreadyLinkedToAnotherEmployee_isRejected() {
        Employee first = createEmployee();
        Employee second = employeeService.create("Grace", "Hopper", "grace@example.com", null, departmentId,
                positionId, LocalDate.of(2024, 3, 1));
        User user = userRepository.save(new User("grace-" + UUID.randomUUID() + "@example.com", "hash", "Grace", "Hopper"));
        employeeService.assignUser(first.getId(), user.getId());

        assertThatThrownBy(() -> employeeService.assignUser(second.getId(), user.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already linked");
    }

    @Test
    void getByUserId_withoutLinkedEmployee_isRejected() {
        assertThatThrownBy(() -> employeeService.getByUserId(UUID.randomUUID()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("No employee profile");
    }
}
