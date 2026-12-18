import { render } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import App from '../App.jsx'
import { AuthProvider } from '../auth/AuthProvider.jsx'

// Draws the whole app on the pretend page, starting at the given address.
// MemoryRouter keeps the address in memory, so tests need no real browser bar.
export function renderApp(path = '/login') {
  const user = userEvent.setup()

  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  )

  return { user }
}

// The shape of an error Axios throws when the backend answers with an error status.
export function apiError(status, data) {
  return { response: { status, data } }
}

// Pretend the user already logged in earlier in this tab.
export function alreadyLoggedIn() {
  sessionStorage.setItem('cms.token', 'existing-token')
}
