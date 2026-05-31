package com.erp.security.context;

import java.util.UUID;

public class TenantContext {

    private static final ThreadLocal<UUID> CONTEXT = new ThreadLocal<>();

    public static void setLocationId(UUID locationId) {
        CONTEXT.set(locationId);
    }

    public static UUID getLocationId() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
