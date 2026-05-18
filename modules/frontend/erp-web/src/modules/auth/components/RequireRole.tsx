import React, { ReactNode } from 'react';
import { useAuth } from '../AuthContext';

interface RequireRoleProps {
  allowedRoles: string[];
  children: ReactNode;
}

export default function RequireRole({ allowedRoles, children }: RequireRoleProps) {
  const { hasAnyRole } = useAuth();

  if (!hasAnyRole(allowedRoles)) {
    return null;
  }

  return <>{children}</>;
}
