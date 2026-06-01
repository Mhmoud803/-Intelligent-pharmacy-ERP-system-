package com.erp.security.service;

import com.erp.inventory.entity.Location;
import com.erp.inventory.repository.LocationRepository;
import com.erp.security.dto.CreateEmployeeRequest;
import com.erp.security.dto.EmployeeResponse;
import com.erp.security.entity.AuthUser;
import com.erp.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeOnboardingService {

    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public EmployeeResponse onboardEmployee(CreateEmployeeRequest request) {
        // Validate if email already exists
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already exists: " + request.getEmail());
        }

        // Validate location based on role
        boolean isGlobalRole = request.getRole() == com.erp.security.model.RoleType.ROLE_FINANCIAL_MANAGER ||
                request.getRole() == com.erp.security.model.RoleType.ROLE_PURCHASES_OFFICER ||
                request.getRole() == com.erp.security.model.RoleType.ROLE_ADMIN ||
                request.getRole() == com.erp.security.model.RoleType.ROLE_GENERAL_MANAGER;

        Location location = null;
        UUID finalLocationId = null;
        String locationName = "Global / HQ";

        if (isGlobalRole) {
            // Global roles do not have a specific location, or default to null
            finalLocationId = null;
        } else {
            if (request.getLocationId() == null) {
                throw new IllegalArgumentException("Location is required for this role");
            }
            location = locationRepository.findById(request.getLocationId())
                    .orElseThrow(() -> new IllegalArgumentException("Invalid Location ID: " + request.getLocationId()));
            finalLocationId = location.getId();
            locationName = location.getLocationName();
        }

        // Create the AuthUser
        AuthUser newUser = AuthUser.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPlainTextPassword()))
                .role(request.getRole())
                .locationId(finalLocationId)
                .build();

        // Save
        newUser = userRepository.save(newUser);

        // Build response DTO
        return EmployeeResponse.builder()
                .id(newUser.getId())
                .fullName(newUser.getFullName())
                .email(newUser.getEmail())
                .role(newUser.getRole())
                .locationName(locationName)
                .build();
    }
}
