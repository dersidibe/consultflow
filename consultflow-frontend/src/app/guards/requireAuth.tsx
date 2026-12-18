import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/app/providers/AuthProvider';

export function requireAuth() {
  const { isAuthenticated, isLoading } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return null; // Will render loading state in the component
  }

  if (!isAuthenticated) {
    return <Navigate to="/auth/login" state={{ from: location }} replace />;
  }

  return null;
}

export function RequireAuth({ children }: { children: React.ReactNode }) {
  const authCheck = requireAuth();
  if (authCheck) return authCheck;
  return <>{children}</>;
}