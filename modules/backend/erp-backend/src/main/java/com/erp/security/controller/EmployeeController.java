package com.erp.security.controller;

import com.erp.security.dto.CreateEmployeeRequest;
import com.erp.security.dto.EmployeeResponse;
import com.erp.security.service.EmployeeOnboardingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeOnboardingService onboardingService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_GENERAL_MANAGER')")
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeResponse response = onboardingService.onboardEmployee(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
