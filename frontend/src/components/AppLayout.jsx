import { NavLink, Outlet, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import './AppLayout.css'

// The frame around every logged-in page: a header on top, the page itself below.
export default function AppLayout() {
  const { signOut } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    signOut() // forgets the token
    // navigate() may return a promise. Nothing has to wait for it, so we mark
    // it as ignored on purpose with "void" (this also satisfies SonarQube).
    void navigate('/login', { replace: true })
  }

  return (
    <>
      <header className="app-header">
        <span className="app-title">Contact Management</span>

        <nav className="app-nav" aria-label="Main">
          <NavLink to="/contacts">Contacts</NavLink>
          <NavLink to="/profile">Profile</NavLink>
        </nav>

        <button type="button" className="logout-button" onClick={handleLogout}>
          Log out
        </button>
      </header>

      <Outlet />
    </>
  )
}