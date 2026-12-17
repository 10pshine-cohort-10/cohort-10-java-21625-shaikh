import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../auth/useAuth.js'

// Login and register make no sense for someone who is already logged in.
// After a fresh login, send them to the page they originally wanted, with its
// ?query and #hash, or to Contacts when they did not ask for anything in particular.
export default function PublicOnlyRoute() {
  const { isAuthenticated } = useAuth()
  const location = useLocation()

  if (isAuthenticated) {
    const wanted = location.state?.from
    const destination = wanted
      ? `${wanted.pathname}${wanted.search ?? ''}${wanted.hash ?? ''}`
      : '/contacts'
    return <Navigate to={destination} replace />
  }

  return <Outlet />
}