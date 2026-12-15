package com.vamsi.gateway.controller;

import com.vamsi.gateway.model.Department;
import com.vamsi.gateway.model.Employee;
import com.vamsi.gateway.model.EmployeeDetails;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class GatewayController {

    private final RestClient employeeClient;
    private final RestClient departmentClient;

    public GatewayController(@Qualifier("employeeClient") RestClient employeeClient,
                             @Qualifier("departmentClient") RestClient departmentClient) {
        this.employeeClient = employeeClient;
        this.departmentClient = departmentClient;
    }

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/api/employees")
    @ResponseBody
    public ResponseEntity<?> employees() {
        try {
            List<Employee> employees = fetchEmployees();
            return ResponseEntity.ok(employees);
        } catch (RestClientException e) {
            return unavailable("employee-service");
        }
    }

    @GetMapping("/api/departments")
    @ResponseBody
    public ResponseEntity<?> departments() {
        try {
            List<Department> departments = fetchDepartments();
            return ResponseEntity.ok(departments);
        } catch (RestClientException e) {
            return unavailable("department-service");
        }
    }

    /** Calls both downstream services and joins the results. */
    @GetMapping("/api/employee-details")
    @ResponseBody
    public ResponseEntity<?> employeeDetails() {
        try {
            Map<Integer, Department> departmentsById = fetchDepartments().stream()
                    .collect(Collectors.toMap(Department::id, Function.identity()));

            List<EmployeeDetails> details = fetchEmployees().stream()
                    .map(e -> {
                        Department d = departmentsById.get(e.departmentId());
                        return new EmployeeDetails(
                                e.id(),
                                e.name(),
                                d != null ? d.name() : "Unknown",
                                d != null ? d.location() : "Unknown");
                    })
                    .toList();
            return ResponseEntity.ok(details);
        } catch (RestClientException e) {
            return unavailable("employee-service or department-service");
        }
    }

    @GetMapping("/health")
    @ResponseBody
    public String health() {
        return "Gateway Service is Healthy";
    }

    @GetMapping("/version")
    @ResponseBody
    public String version() {
        return "Gateway Service Version 1.0";
    }

    private List<Employee> fetchEmployees() {
        return employeeClient.get().uri("/employees").retrieve()
                .body(new ParameterizedTypeReference<List<Employee>>() { });
    }

    private List<Department> fetchDepartments() {
        return departmentClient.get().uri("/departments").retrieve()
                .body(new ParameterizedTypeReference<List<Department>>() { });
    }

    private ResponseEntity<Map<String, String>> unavailable(String service) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", service + " is unavailable"));
    }
}
