/**
 * Routes users to appropriate dashboard based on their role
 * @param {string} role - The role name from the database (e.g., "inventory_manager", "supply_chain_manager")
 * @returns {string} - The path to redirect to
 */
export function routeByRole(role) {
  // Normalize role name (handle both snake_case and spaces)
  const normalizedRole = role.toLowerCase().replace(/\s+/g, '_');

  switch (normalizedRole) {
    case "inventory_manager":
    case "warehouse_clerk":
    case "main_warehouse_manager":
    case "pharmacy_manager":
      return "/inventory/dashboard";

    case "supply_chain_manager":
    case "procurement_officer":
      return "/purchases/dashboard";

    case "admin":
      return "/admin/dashboard";

    default:
      return "/unauthorized";
  }
}

