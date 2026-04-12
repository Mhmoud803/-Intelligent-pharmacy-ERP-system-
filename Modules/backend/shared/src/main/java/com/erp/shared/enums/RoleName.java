package com.erp.shared.enums;

public enum RoleName {
    INVENTORY_MANAGER("inventory_manager"),
    SUPPLY_CHAIN_MANAGER("supply_chain_manager"),
    PROCUREMENT_OFFICER("procurement_officer"),
    WAREHOUSE_CLERK("warehouse_clerk"),
    PHARMACY_MANAGER("pharmacy_manager"),
    MAIN_WAREHOUSE_MANAGER("main_warehouse_manager"),
    ADMIN("admin");

    private final String value;

    RoleName(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static RoleName fromString(String value) {
        for (RoleName role : RoleName.values()) {
            if (role.value.equalsIgnoreCase(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + value);
    }

    // Helper method to get display name for frontend
    public String getDisplayName() {
        return value.replace("_", " ");
    }
}

