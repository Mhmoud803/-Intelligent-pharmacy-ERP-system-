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

        // Retrieve the location to map the response and ensure it exists
        Location location = locationRepository.findById(request.getLocationId())
                .orElseThrow(() -> new IllegalArgumentException("Invalid Location ID: " + request.getLocationId()));

        // Create the AuthUser
        AuthUser newUser = AuthUser.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPlainTextPassword()))
                .role(request.getRole())
                .locationId(location.getId())
                .build();

        // Save
        newUser = userRepository.save(newUser);

        // Build response DTO
        return EmployeeResponse.builder()
                .id(newUser.getId())
                .fullName(newUser.getFullName())
                .email(newUser.getEmail())
                .role(newUser.getRole())
                .locationName(location.getLocationName())
                .build();
    }
}
