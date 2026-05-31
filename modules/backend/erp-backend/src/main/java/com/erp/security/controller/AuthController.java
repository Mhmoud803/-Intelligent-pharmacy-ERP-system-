package com.erp.security.controller;

import com.erp.security.entity.AuthUser;
import com.erp.security.repository.UserRepository;
import com.erp.security.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(@RequestBody LoginRequest request) {
        
        // Authenticate credentials against the CustomUserDetailsService via AuthenticationManager
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        // Extract roles (removing the "ROLE_" prefix if it exists so JwtUtil gets the raw role name)
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .collect(Collectors.toList());

        // Fetch user from DB to get locationId
        AuthUser user = userRepository.findByEmail(request.getUsername()).orElse(null);
        UUID locationId = (user != null) ? user.getLocationId() : null;

        // Generate token
        String jwt = jwtUtil.generateToken(authentication.getName(), roles, locationId);

        return ResponseEntity.ok(new JwtResponse(jwt, roles));
    }

    // Inner DTO classes
    public static class LoginRequest {
        private String username;
        private String password;
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class JwtResponse {
        private String token;
        private List<String> roles;
        
        public JwtResponse() {}
        public JwtResponse(String token, List<String> roles) { 
            this.token = token; 
            this.roles = roles;
        }
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public List<String> getRoles() { return roles; }
        public void setRoles(List<String> roles) { this.roles = roles; }
    }
}
