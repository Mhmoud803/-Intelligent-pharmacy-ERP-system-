import { Navigate } from 'react-router-dom';
import { useAuth } from '../AuthContext';
import { getPostLoginPath } from '../authUtils';

export default function RootRedirect() {
  const { isAuthenticated, roles } = useAuth();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return <Navigate to={getPostLoginPath(roles)} replace />;
}
