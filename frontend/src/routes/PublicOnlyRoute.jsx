import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../auth/useAuth.js'

// Login and register make no sense for someone who is already logged in.
// After a fresh login, send them to the page they originally wanted (or Contacts).
export default function PublicOnlyRoute() {
  const { isAuthenticated } = useAuth()
  const location = useLocation()

  if (isAuthenticated) {
    const destination = location.state?.from?.pathname ?? '/contacts'
    return <Navigate to={destination} replace />
  }

  return <Outlet />
}