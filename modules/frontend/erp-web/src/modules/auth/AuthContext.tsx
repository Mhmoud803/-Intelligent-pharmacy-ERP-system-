import React, { createContext, useContext, useState, ReactNode } from 'react';
import { parseJwt, extractRolesFromToken, extractLocationIdFromToken } from './authUtils';
import { queryClient } from '../../lib/query/config';
import { useLogout } from './useLogout';

interface AuthState {
  isAuthenticated: boolean;
  token: string | null;
  roles: string[];
  username: string | null;
  locationId: string | null;
}

interface AuthContextType extends AuthState {
  login: (token: string, roles: string[]) => void;
  logout: () => void;
  hasRole: (role: string) => boolean;
  hasAnyRole: (roles: string[]) => boolean;
}

const AuthContext = createContext<AuthContextType | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [authState, setAuthState] = useState<AuthState>(() => {
    const token = localStorage.getItem('jwt_token');
    const rolesStr = localStorage.getItem('jwt_roles');
    let roles: string[] = [];
    
    try {
      if (rolesStr) roles = JSON.parse(rolesStr);
    } catch(e) {}

    let username = null;
    let locationId: string | null = null;
    let isAuthenticated = false;

    if (token) {
      const decoded = parseJwt(token);
      const exp = typeof decoded?.exp === 'number' ? decoded.exp : 0;
      if (decoded && exp * 1000 > Date.now()) {
        isAuthenticated = true;
        username = typeof decoded.sub === 'string' ? decoded.sub : null;
        if (!roles.length) {
          roles = extractRolesFromToken(token);
        }
        locationId = extractLocationIdFromToken(token);
      } else {
        // Token is expired
        localStorage.removeItem('jwt_token');
        localStorage.removeItem('jwt_roles');
      }
    }

    return { isAuthenticated, token, roles, username, locationId };
  });

  const login = (token: string, roles: string[]) => {
    localStorage.setItem('jwt_token', token);
    localStorage.setItem('jwt_roles', JSON.stringify(roles));
    
    const decoded = parseJwt(token);
    const username = typeof decoded?.sub === 'string' ? decoded.sub : null;
    const locationId = extractLocationIdFromToken(token);

    setAuthState({ isAuthenticated: true, token, roles, username, locationId });
  };

  const executeLogout = useLogout();

  const logout = () => {
    setAuthState({ isAuthenticated: false, token: null, roles: [], username: null, locationId: null });
    executeLogout();
  };

  const hasRole = (role: string) => authState.roles.includes(role);
  
  const hasAnyRole = (roles: string[]) => {
    if (!roles || roles.length === 0) return true;
    return roles.some(r => authState.roles.includes(r));
  };

  return (
    <AuthContext.Provider value={{ ...authState, login, logout, hasRole, hasAnyRole }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
