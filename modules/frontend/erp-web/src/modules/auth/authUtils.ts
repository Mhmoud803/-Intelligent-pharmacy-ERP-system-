export function parseJwt(token: string): Record<string, unknown> | null {
  try {
    const base64Url = token.split('.')[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const jsonPayload = decodeURIComponent(
      window
        .atob(base64)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    );
    return JSON.parse(jsonPayload);
  } catch {
    return null;
  }
}

export function normalizeRole(role: string): string {
  return role.startsWith('ROLE_') ? role : `ROLE_${role}`;
}

export function getPostLoginPath(roles: string[]): string {
  if (!roles.length) return '/portal';

  if (roles.length > 1) return '/portal';

  return getPathForRole(roles[0]);
}

export function getPathForRole(role: string): string {
  switch (normalizeRole(role)) {
    case 'ROLE_WAREHOUSE_CLERK':
      return '/warehouse';
    case 'ROLE_INVENTORY_MANAGER':
      return '/inventory';
    case 'ROLE_PURCHASES_OFFICER':
      return '/purchases';
    case 'ROLE_PHARMACIST':
      return '/pos';
    case 'ROLE_FINANCIAL_MANAGER':
      return '/financial';
    case 'ROLE_ADMIN':
    case 'ROLE_GENERAL_MANAGER':
      return '/portal';
    default:
      return '/portal';
  }
}

export function extractRolesFromToken(token: string): string[] {
  const decoded = parseJwt(token);
  if (!decoded) return [];

  // Handle both 'roles' and 'role' claim keys
  const rolesClaim = decoded.roles || decoded.role;
  
  if (Array.isArray(rolesClaim)) {
    return rolesClaim.filter((r): r is string => typeof r === 'string');
  } else if (typeof rolesClaim === 'string') {
    // If it's a comma-separated string or a single string
    return rolesClaim.split(',').map(r => r.trim()).filter(Boolean);
  }
  
  return [];
}
