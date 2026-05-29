import { useCallback } from 'react';
import { queryClient } from '../../lib/query/config';

export function useLogout() {
  return useCallback(() => {
    // Clear tokens and user info from storage
    localStorage.removeItem('jwt_token');
    localStorage.removeItem('jwt_roles');
    localStorage.removeItem('user');
    
    // Clear React Query cache to prevent data leaks between sessions
    queryClient.clear();
    
    // Hard navigate to login page to reset entire application state
    window.location.href = '/login';
  }, []);
}
