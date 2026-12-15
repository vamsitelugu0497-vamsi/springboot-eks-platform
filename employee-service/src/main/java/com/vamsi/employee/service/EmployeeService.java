package com.vamsi.employee.service;

import com.vamsi.employee.model.Employee;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class EmployeeService {

    private static final List<Employee> EMPLOYEES = List.of(
            new Employee(1, "Vamsi", 1),
            new Employee(2, "Rahul", 2),
            new Employee(3, "Kiran", 3),
            new Employee(4, "Priya", 4)
    );

    public List<Employee> getEmployees() {
        return EMPLOYEES;
    }

    public Optional<Employee> getEmployee(int id) {
        return EMPLOYEES.stream().filter(e -> e.id() == id).findFirst();
    }
}
