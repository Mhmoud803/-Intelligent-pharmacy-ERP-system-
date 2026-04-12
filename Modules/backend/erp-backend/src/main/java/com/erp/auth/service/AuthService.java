package com.erp.auth.service;

import com.erp.auth.dto.LoginRequest;
import com.erp.auth.dto.LoginResponse;
import com.erp.auth.repository.RoleRepository;
import com.erp.auth.repository.UserRepository;
import com.erp.shared.entity.Role;
import com.erp.shared.entity.User;
import com.erp.shared.exception.BusinessException;
import com.erp.shared.exception.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public LoginResponse login(LoginRequest request) {
        // Find user by email
        User user = userRepository.findByEmailWithRole(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid email or password"));

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Invalid email or password");
        }

        // Check if user is active
        if (user.getStatus() != com.erp.shared.enums.UserStatus.ACTIVE) {
            throw new BusinessException("User account is not active");
        }

        // Get role name
        String roleName = getRoleName(user);

        // Build response (no token needed anymore)
        LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo();
        userInfo.setUserId(user.getUserId());
        userInfo.setUserName(user.getUserName());
        userInfo.setEmail(user.getEmail());
        userInfo.setFullName(user.getFullName());
        userInfo.setRole(roleName);

        LoginResponse response = new LoginResponse();
        response.setToken(""); // Empty token - auth removed
        response.setRole(roleName);
        response.setUser(userInfo);

        return response;
    }

    private String getRoleName(User user) {
        if (user.getRole() != null) {
            return user.getRole().getRoleName();
        }
        
        // Fallback: get role from role_id
        if (user.getRoleId() != null) {
            Optional<Role> role = roleRepository.findById(user.getRoleId());
            if (role.isPresent()) {
                return role.get().getRoleName();
            }
        }
        
        throw new BusinessException("User role not found");
    }
}

