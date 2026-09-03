package com.nexerp.hr.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.OrderNumberGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.hr.domain.Department;
import com.nexerp.hr.domain.Employee;
import com.nexerp.hr.domain.EmployeeStatus;
import com.nexerp.hr.domain.Position;
import com.nexerp.hr.repository.EmployeeRepository;
import com.nexerp.notifications.domain.NotificationType;
import com.nexerp.notifications.service.NotificationService;
import com.nexerp.users.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@Transactional
public class EmployeeService {

    private static final Specification<Employee> NOT_DELETED =
            (root, query, cb) -> cb.isNull(root.get("deletedAt"));

    private final EmployeeRepository employeeRepository;
    private final DepartmentService departmentService;
    private final PositionService positionService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final OrderNumberGenerator orderNumberGenerator;

    public EmployeeService(EmployeeRepository employeeRepository, DepartmentService departmentService,
                            PositionService positionService, UserService userService,
                            NotificationService notificationService, AuditService auditService,
                            OrderNumberGenerator orderNumberGenerator) {
        this.employeeRepository = employeeRepository;
        this.departmentService = departmentService;
        this.positionService = positionService;
        this.userService = userService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional(readOnly = true)
    public Page<Employee> list(String search, UUID departmentId, UUID positionId, EmployeeStatus status,
                                Pageable pageable) {
        Specification<Employee> spec = Specification.allOf(
                NOT_DELETED,
                departmentId == null ? null : (root, query, cb) -> cb.equal(root.get("department").get("id"), departmentId),
                positionId == null ? null : (root, query, cb) -> cb.equal(root.get("position").get("id"), positionId),
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                (search == null || search.isBlank()) ? null : (root, query, cb) -> {
                    String like = "%" + search.toLowerCase() + "%";
                    return cb.or(
                            cb.like(cb.lower(root.get("firstName")), like),
                            cb.like(cb.lower(root.get("lastName")), like),
                            cb.like(cb.lower(root.get("employeeNumber")), like));
                }
        );
        Page<Employee> page = employeeRepository.findAll(spec, pageable);
        employeeRepository.findAllWithDetailsByIdIn(page.getContent().stream().map(Employee::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public Employee get(UUID id) {
        return employeeRepository.findByIdWithDetails(id)
                .filter(e -> !e.isDeleted())
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    @Transactional(readOnly = true)
    public Employee getByUserId(UUID userId) {
        return employeeRepository.findByUserIdWithDetails(userId)
                .filter(e -> !e.isDeleted())
                .orElseThrow(() -> ApiException.notFound("No employee profile is linked to your account"));
    }

    public Employee create(String firstName, String lastName, String email, String phone, UUID departmentId,
                            UUID positionId, LocalDate hireDate) {
        Department department = departmentId == null ? null : departmentService.get(departmentId);
        Position position = positionId == null ? null : positionService.get(positionId);
        String employeeNumber = orderNumberGenerator.generate("EMP", employeeRepository::countByEmployeeNumberStartingWith);

        Employee saved = employeeRepository.save(
                new Employee(employeeNumber, firstName, lastName, email, phone, department, position, hireDate));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.EMPLOYEE_CREATED, "Employee",
                saved.getId().toString(), null);
        return saved;
    }

    public Employee update(UUID id, String firstName, String lastName, String email, String phone,
                            UUID departmentId, UUID positionId, EmployeeStatus status, LocalDate terminationDate) {
        Employee employee = get(id);
        employee.setFirstName(firstName);
        employee.setLastName(lastName);
        employee.setEmail(email);
        employee.setPhone(phone);
        employee.setDepartment(departmentId == null ? null : departmentService.get(departmentId));
        employee.setPosition(positionId == null ? null : positionService.get(positionId));
        employee.setStatus(status);
        employee.setTerminationDate(terminationDate);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.EMPLOYEE_UPDATED, "Employee",
                id.toString(), null);
        return employee;
    }

    public Employee assignUser(UUID id, UUID userId) {
        Employee employee = get(id);
        if (userId != null) {
            userService.get(userId);
            if (employeeRepository.findByUserIdWithDetails(userId).filter(e -> !e.getId().equals(id)).isPresent()) {
                throw ApiException.conflict("That user account is already linked to another employee");
            }
        }
        employee.setUserId(userId);
        if (userId != null) {
            notificationService.notify(userId, NotificationType.EMPLOYEE_ACCOUNT_LINKED, "Employee profile linked",
                    "Your account has been linked to the employee profile for " + employee.getFirstName() + " "
                            + employee.getLastName() + ".", "/hr/employees/me");
        }
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.EMPLOYEE_USER_ASSIGNED, "Employee",
                id.toString(), null);
        return employee;
    }

    public void delete(UUID id) {
        Employee employee = get(id);
        employee.markDeleted();
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.EMPLOYEE_DELETED, "Employee",
                id.toString(), null);
    }
}
