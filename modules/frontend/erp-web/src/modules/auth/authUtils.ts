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
  if (!roles.length) return '/hub';

  if (roles.length > 1) return '/hub';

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
    case 'ROLE_GENERAL_MANAGER':
      return '/hub';
    default:
      return '/hub';
  }
}

export function extractRolesFromToken(token: string): string[] {
  const decoded = parseJwt(token);
  const roles = decoded?.roles;
  if (Array.isArray(roles)) {
    return roles.filter((r): r is string => typeof r === 'string');
  }
  return [];
}
