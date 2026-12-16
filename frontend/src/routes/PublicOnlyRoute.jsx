import { Navigate, Outlet } from 'react-router'
import { useAuth } from '../auth/useAuth.js'

// Login and register make no sense for someone who is already logged in.
export default function PublicOnlyRoute() {
  const { isAuthenticated } = useAuth()

  if (isAuthenticated) {
    return <Navigate to="/contacts" replace />
  }

  return <Outlet />
}