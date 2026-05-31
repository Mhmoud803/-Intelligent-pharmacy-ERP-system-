package com.erp.security.dto;

import com.erp.security.model.RoleType;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class EmployeeResponse {
    private UUID id;
    private String fullName;
    private String email;
    private RoleType role;
    private String locationName;
}
