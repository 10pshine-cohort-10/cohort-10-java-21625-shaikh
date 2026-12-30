import { screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as authApi from './api/authApi.js'
import { alreadyLoggedIn, renderApp } from './test/renderApp.jsx'

vi.mock('./api/authApi.js')


// The profile page asks for the user's details; here that request simply never answers.
vi.mock('./api/usersApi.js', () => ({
  getProfile: () => new Promise(() => {}),
  changePassword: () => new Promise(() => {}),
}))

const SESSION = { token: 'jwt-token', tokenType: 'Bearer', expiresInSeconds: 86400 }

describe('route guards', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it.each(['/contacts', '/profile'])('sends a logged-out visitor from %s to the login page', (path) => {
    renderApp(path)

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })

  it('sends the root address to the contacts page for a logged-in user', () => {
    alreadyLoggedIn()
    renderApp('/')

    expect(screen.getByRole('heading', { name: 'Contacts' })).toBeInTheDocument()
  })

  it('sends an unknown address back to the login page when logged out', () => {
    renderApp('/no-such-page')

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })

  it.each(['/login', '/register'])('sends a logged-in user away from %s', (path) => {
    alreadyLoggedIn()
    renderApp(path)

    expect(screen.getByRole('heading', { name: 'Contacts' })).toBeInTheDocument()
  })

  it('returns to the page the visitor first asked for after logging in', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { user } = renderApp('/profile')

    await user.type(screen.getByLabelText('Email or phone number'), 'demo@example.com')
    await user.type(screen.getByLabelText('Password'), 'TestPass123')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('heading', { name: 'My profile' })).toBeInTheDocument()
  })
})

describe('header and logout', () => {
  it('shows the header with both links on logged-in pages', () => {
    alreadyLoggedIn()
    renderApp('/contacts')

    expect(screen.getByRole('navigation', { name: 'Main' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Contacts' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Profile' })).toBeInTheDocument()
  })

  it('does not show the header on the login page', () => {
    renderApp('/login')

    expect(screen.queryByRole('navigation', { name: 'Main' })).not.toBeInTheDocument()
  })

  it('moves between pages with the header links', async () => {
    alreadyLoggedIn()
    const { user } = renderApp('/contacts')

    await user.click(screen.getByRole('link', { name: 'Profile' }))

    expect(screen.getByRole('heading', { name: 'My profile' })).toBeInTheDocument()
  })

  it('logs out: clears the token and shows the login page without the header', async () => {
    alreadyLoggedIn()
    const { user } = renderApp('/contacts')

    await user.click(screen.getByRole('button', { name: 'Log out' }))

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(screen.queryByRole('navigation', { name: 'Main' })).not.toBeInTheDocument()
    expect(sessionStorage.getItem('cms.token')).toBeNull()
  })
})
