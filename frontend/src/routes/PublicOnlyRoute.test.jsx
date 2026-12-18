import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { describe, expect, it } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider.jsx'
import { alreadyLoggedIn } from '../test/renderApp.jsx'
import PublicOnlyRoute from './PublicOnlyRoute.jsx'

// Shows the full address it ended up at, so tests can check the ?query and #hash too.
function Where() {
  const location = useLocation()
  return <p>{`at ${location.pathname}${location.search}${location.hash}`}</p>
}

function renderLoginAt(entry) {
  render(
    <MemoryRouter initialEntries={[entry]}>
      <AuthProvider>
        <Routes>
          <Route element={<PublicOnlyRoute />}>
            <Route path="/login" element={<p>login page</p>} />
          </Route>
          <Route path="/profile" element={<Where />} />
          <Route path="/contacts" element={<Where />} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('PublicOnlyRoute', () => {
  it('shows the login page to a logged-out visitor', () => {
    renderLoginAt('/login')

    expect(screen.getByText('login page')).toBeInTheDocument()
  })

  it('sends a logged-in visitor to the page they asked for, keeping its query and hash', () => {
    alreadyLoggedIn()
    renderLoginAt({
      pathname: '/login',
      state: { from: { pathname: '/profile', search: '?tab=details', hash: '#contact' } },
    })

    expect(screen.getByText('at /profile?tab=details#contact')).toBeInTheDocument()
  })

  it('works when the saved address has no query or hash', () => {
    alreadyLoggedIn()
    renderLoginAt({ pathname: '/login', state: { from: { pathname: '/profile' } } })

    expect(screen.getByText('at /profile')).toBeInTheDocument()
  })

  it('falls back to the contacts page when no page was asked for', () => {
    alreadyLoggedIn()
    renderLoginAt('/login')

    expect(screen.getByText('at /contacts')).toBeInTheDocument()
  })
})