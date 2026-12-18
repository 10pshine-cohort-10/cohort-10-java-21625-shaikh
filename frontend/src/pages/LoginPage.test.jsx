import { screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as authApi from '../api/authApi.js'
import { apiError, renderApp } from '../test/renderApp.jsx'

// The backend is replaced by a fake, so these tests need no server.
vi.mock('../api/authApi.js')

const SESSION = { token: 'jwt-token', tokenType: 'Bearer', expiresInSeconds: 86400 }

async function fillAndSubmit(user, identifier, password) {
  await user.type(screen.getByLabelText('Email or phone number'), identifier)
  await user.type(screen.getByLabelText('Password'), password)
  await user.click(screen.getByRole('button', { name: 'Log in' }))
}

describe('login screen', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('asks for both boxes and does not call the backend when the form is empty', async () => {
    const { user } = renderApp('/login')

    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(screen.getByRole('alert')).toHaveTextContent(
      'Enter your email or phone number and your password.',
    )
    expect(authApi.login).not.toHaveBeenCalled()
  })

  it('logs in and shows the contacts page', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { user } = renderApp('/login')

    await fillAndSubmit(user, 'demo@example.com', 'TestPass123')

    expect(await screen.findByRole('heading', { name: 'Contacts' })).toBeInTheDocument()
    expect(authApi.login).toHaveBeenCalledWith({
      identifier: 'demo@example.com',
      password: 'TestPass123',
    })
    expect(sessionStorage.getItem('cms.token')).toBe('jwt-token')
  })

  it('accepts a phone number as the identifier', async () => {
    authApi.login.mockResolvedValue(SESSION)
    const { user } = renderApp('/login')

    await fillAndSubmit(user, '+923001234567', 'TestPass123')

    expect(await screen.findByRole('heading', { name: 'Contacts' })).toBeInTheDocument()
    expect(authApi.login).toHaveBeenCalledWith({
      identifier: '+923001234567',
      password: 'TestPass123',
    })
  })

  it('shows the backend message and stays on the page after a wrong password', async () => {
    authApi.login.mockRejectedValue(
      apiError(401, { message: 'Invalid email/phone or password' }),
    )
    const { user } = renderApp('/login')

    await fillAndSubmit(user, 'demo@example.com', 'WrongPass999')

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email/phone or password')
    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(sessionStorage.getItem('cms.token')).toBeNull()
  })

  it('says the server cannot be reached when the backend is down', async () => {
    authApi.login.mockRejectedValue(apiError(502, 'Bad Gateway'))
    const { user } = renderApp('/login')

    await fillAndSubmit(user, 'demo@example.com', 'TestPass123')

    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach the server')
  })

  it('shows an error and lets the user try again when the request times out', async () => {
    // A timeout has no response at all, just an error code.
    authApi.login.mockRejectedValue({ code: 'ECONNABORTED', message: 'timeout of 15000ms exceeded' })
    const { user } = renderApp('/login')

    await fillAndSubmit(user, 'demo@example.com', 'TestPass123')

    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach the server')
    expect(screen.getByRole('button', { name: 'Log in' })).toBeEnabled()
  })

  it('disables the button while the request is running, so it cannot be sent twice', async () => {
    let finish
    authApi.login.mockReturnValue(
      new Promise((resolve) => {
        finish = resolve
      }),
    )
    const { user } = renderApp('/login')

    await fillAndSubmit(user, 'demo@example.com', 'TestPass123')

    expect(await screen.findByRole('button', { name: 'Logging in...' })).toBeDisabled()

    finish(SESSION)
    expect(await screen.findByRole('heading', { name: 'Contacts' })).toBeInTheDocument()
  })

  it('links to the registration page', async () => {
    const { user } = renderApp('/login')

    await user.click(screen.getByRole('link', { name: 'Register' }))

    expect(screen.getByRole('heading', { name: 'Create an account' })).toBeInTheDocument()
  })
})