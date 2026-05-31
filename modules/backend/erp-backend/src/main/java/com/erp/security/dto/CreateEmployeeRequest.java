package com.erp.security.dto;

import com.erp.security.model.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CreateEmployeeRequest {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    private String plainTextPassword;

    @NotNull(message = "Role is required")
    private RoleType role;

    @NotNull(message = "Location ID is required")
    private UUID locationId;
}
