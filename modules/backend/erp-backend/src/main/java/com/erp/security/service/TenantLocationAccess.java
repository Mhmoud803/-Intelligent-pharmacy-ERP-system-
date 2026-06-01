package com.erp.security.service;

import com.erp.security.context.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/**
 * Enforces that location-scoped users may only read data for their JWT-bound location.
 */
@Service
public class TenantLocationAccess {

    public UUID resolveForRead(UUID requestedLocationId) {
        UUID bound = resolveBoundLocation();
        if (bound != null) {
            if (requestedLocationId != null && !requestedLocationId.equals(bound)) {
                throw new AccessDeniedException(
                        "Access denied: you may only view stock for your assigned location");
            }
            return bound;
        }
        if (requestedLocationId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No warehouse location assigned to this user. Contact an administrator.");
        }
        return requestedLocationId;
    }

    public UUID requireAssignedLocation() {
        UUID bound = resolveBoundLocation();
        if (bound == null) {
            throw new AccessDeniedException("No warehouse location assigned to this user");
        }
        return bound;
    }

    private UUID resolveBoundLocation() {
        UUID bound = TenantContext.getLocationId();
        if (bound != null) {
            return bound;
        }
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return null;
        }
        HttpServletRequest request = attrs.getRequest();
        Object claim = request.getAttribute("erp.locationId");
        if (claim instanceof UUID uuid) {
            return uuid;
        }
        return null;
    }
}
