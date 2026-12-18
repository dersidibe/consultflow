import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/app/providers/AuthProvider';

export function useRequireAuth() {
  const { isAuthenticated, isLoading } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return { isLoading: true, isAuthenticated: false, location };
  }

  if (!isAuthenticated) {
    return { isLoading: false, isAuthenticated: false, location };
  }

  return { isLoading: false, isAuthenticated: true, location: null };
}

export function RequireAuth({ children }: { children: React.ReactNode }) {
  const { isLoading, isAuthenticated, location } = useRequireAuth();

  if (isLoading) {
    return null;
  }

  if (!isAuthenticated) {
    return <Navigate to="/auth/login" state={{ from: location }} replace />;
  }

  return <>{children}</>;
}