package com.vamsi.department.service;

import com.vamsi.department.model.Department;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class DepartmentService {

    private static final List<Department> DEPARTMENTS = List.of(
            new Department(1, "SRE", "Hyderabad"),
            new Department(2, "DevOps", "Bengaluru"),
            new Department(3, "Cloud Engineering", "Pune"),
            new Department(4, "Platform Engineering", "Chennai")
    );

    public List<Department> getDepartments() {
        return DEPARTMENTS;
    }

    public Optional<Department> getDepartment(int id) {
        return DEPARTMENTS.stream().filter(d -> d.id() == id).findFirst();
    }
}
