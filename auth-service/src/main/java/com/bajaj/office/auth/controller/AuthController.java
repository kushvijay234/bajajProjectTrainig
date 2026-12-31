package com.bajaj.office.auth.controller;

import com.bajaj.office.auth.entity.Employee;
import com.bajaj.office.auth.entity.Role;
import com.bajaj.office.auth.repository.EmployeeRepository;
import com.bajaj.office.auth.repository.RoleRepository;
import com.bajaj.office.auth.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication & Roles", description = "Common login, registration, roles, and employee account management")
public class AuthController {

    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(EmployeeRepository employeeRepository,
                          RoleRepository roleRepository,
                          PasswordEncoder passwordEncoder,
                          JwtUtil jwtUtil) {
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    @Operation(summary = "Common login for EMPLOYEE, HR, ADMIN, and FINANCE_HEAD")
    public Map<String, Object> login(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("email and password are required");
        }

        Employee employee = employeeRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!employee.isActive()) {
            throw new IllegalArgumentException("Account is inactive");
        }

        if (!passwordEncoder.matches(password, employee.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        String roleName = employee.getRole().getRoleName();
        String token = jwtUtil.generateToken(
                employee.getEmail(),
                roleName,
                employee.getEmployeeCode(),
                employee.getFullName(),
                employee.getDepartment()
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", token);
        response.put("id", employee.getId());
        response.put("employeeCode", employee.getEmployeeCode());
        response.put("fullName", employee.getFullName());
        response.put("email", employee.getEmail());
        response.put("department", employee.getDepartment());
        response.put("role", roleName);
        return response;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new employee with a role from the roles table")
    public Employee register(@RequestBody Map<String, Object> request) {
        String employeeCode = getRequired(request, "employeeCode");
        String fullName = getRequired(request, "fullName");
        String email = getRequired(request, "email").toLowerCase();
        String password = getRequired(request, "password");
        String roleName = getRequired(request, "roleName").toUpperCase();
        String department = request.get("department") != null
                ? String.valueOf(request.get("department")).toUpperCase()
                : roleName;

        if (employeeRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered: " + email);
        }
        if (employeeRepository.existsByEmployeeCode(employeeCode)) {
            throw new IllegalArgumentException("Employee code already exists: " + employeeCode);
        }

        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleName));

        Employee employee = new Employee();
        employee.setEmployeeCode(employeeCode);
        employee.setFullName(fullName);
        employee.setEmail(email);
        employee.setPassword(passwordEncoder.encode(password));
        employee.setDepartment(department);
        employee.setRole(role);
        employee.setActive(true);
        return employeeRepository.save(employee);
    }

    @GetMapping("/me")
    @Operation(summary = "Get currently logged-in employee profile")
    public Employee me(Authentication authentication) {
        String email = authentication.getName();
        return employeeRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + email));
    }

    @GetMapping("/roles")
    @Operation(summary = "List all roles")
    public List<Role> getRoles() {
        return roleRepository.findAll();
    }

    @GetMapping("/employees")
    @Operation(summary = "List all employees (requires valid JWT)")
    public List<Employee> getEmployees() {
        return employeeRepository.findAll();
    }

    @DeleteMapping("/employees/{id}")
    @Operation(summary = "Delete an employee account (requires valid JWT)")
    public String deleteEmployee(@PathVariable Long id) {
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found with ID: " + id));
        employeeRepository.delete(emp);
        return "Employee deleted successfully";
    }

    private String getRequired(Map<String, Object> body, String key) {
        Object val = body != null ? body.get(key) : null;
        if (val == null || String.valueOf(val).isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return String.valueOf(val).trim();
    }
}
