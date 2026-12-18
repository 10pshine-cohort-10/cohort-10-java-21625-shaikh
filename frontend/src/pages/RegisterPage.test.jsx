import { screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as authApi from '../api/authApi.js'
import { apiError, renderApp } from '../test/renderApp.jsx'

vi.mock('../api/authApi.js')

const SESSION = { token: 'jwt-token', tokenType: 'Bearer', expiresInSeconds: 86400 }

const EMAIL = 'Email'
const PHONE = 'Phone number'
const PASSWORD = 'Password (8 or more characters)'
const CONFIRM = 'Confirm password'

async function type(user, label, text) {
  await user.type(screen.getByLabelText(label), text)
}

async function submit(user) {
  await user.click(screen.getByRole('button', { name: 'Create account' }))
}

describe('registration screen', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('asks for an email or a phone number and does not call the backend', async () => {
    const { user } = renderApp('/register')

    await submit(user)

    expect(screen.getByRole('alert')).toHaveTextContent('Enter an email, a phone number, or both.')
    expect(screen.getByText('Use at least 8 characters.')).toBeInTheDocument()
    expect(authApi.register).not.toHaveBeenCalled()
  })

  it('rejects a password that is too short', async () => {
    const { user } = renderApp('/register')

    await type(user, EMAIL, 'new@example.com')
    await type(user, PASSWORD, 'abc12')
    await type(user, CONFIRM, 'abc12')
    await submit(user)

    expect(screen.getByText('Use at least 8 characters.')).toBeInTheDocument()
    expect(authApi.register).not.toHaveBeenCalled()
  })

  it('rejects a password that is too long in bytes, even if it is short in characters', async () => {
    const { user } = renderApp('/register')
    // 40 characters, but 80 bytes in UTF-8, which BCrypt cannot handle.
    const tooLong = '\u00e9'.repeat(40)

    await type(user, EMAIL, 'new@example.com')
    await type(user, PASSWORD, tooLong)
    await type(user, CONFIRM, tooLong)
    await submit(user)

    expect(screen.getByText('Password is too long (72 bytes at most).')).toBeInTheDocument()
    expect(authApi.register).not.toHaveBeenCalled()
  })

  it('rejects two passwords that do not match', async () => {
    const { user } = renderApp('/register')

    await type(user, EMAIL, 'new@example.com')
    await type(user, PASSWORD, 'TestPass123')
    await type(user, CONFIRM, 'TestPass124')
    await submit(user)

    expect(screen.getByText('The two passwords do not match.')).toBeInTheDocument()
    expect(authApi.register).not.toHaveBeenCalled()
  })

  it('rejects a phone number that is not made of digits', async () => {
    const { user } = renderApp('/register')

    await type(user, PHONE, '12ab')
    await type(user, PASSWORD, 'TestPass123')
    await type(user, CONFIRM, 'TestPass123')
    await submit(user)

    expect(
      screen.getByText('Use 7 to 15 digits, with an optional + at the start.'),
    ).toBeInTheDocument()
    expect(authApi.register).not.toHaveBeenCalled()
  })

  it('registers with an email, logs in with the returned token, and never sends the confirmation box', async () => {
    authApi.register.mockResolvedValue(SESSION)
    const { user } = renderApp('/register')

    await type(user, EMAIL, 'new@example.com')
    await type(user, PASSWORD, 'TestPass123')
    await type(user, CONFIRM, 'TestPass123')
    await submit(user)

    expect(await screen.findByRole('heading', { name: 'Contacts' })).toBeInTheDocument()
    expect(authApi.register).toHaveBeenCalledWith({
      email: 'new@example.com',
      phone: '',
      password: 'TestPass123',
    })
    // Registration already returns a token, so no second login request is made.
    expect(authApi.login).not.toHaveBeenCalled()
    expect(sessionStorage.getItem('cms.token')).toBe('jwt-token')
  })

  it('registers with a phone number only', async () => {
    authApi.register.mockResolvedValue(SESSION)
    const { user } = renderApp('/register')

    await type(user, PHONE, '+923001234567')
    await type(user, PASSWORD, 'TestPass123')
    await type(user, CONFIRM, 'TestPass123')
    await submit(user)

    expect(await screen.findByRole('heading', { name: 'Contacts' })).toBeInTheDocument()
    expect(authApi.register).toHaveBeenCalledWith({
      email: '',
      phone: '+923001234567',
      password: 'TestPass123',
    })
    expect(authApi.login).not.toHaveBeenCalled()
  })

  it('shows the backend message when the email is already registered', async () => {
    authApi.register.mockRejectedValue(apiError(409, { message: 'Email is already registered' }))
    const { user } = renderApp('/register')

    await type(user, EMAIL, 'taken@example.com')
    await type(user, PASSWORD, 'TestPass123')
    await type(user, CONFIRM, 'TestPass123')
    await submit(user)

    expect(await screen.findByRole('alert')).toHaveTextContent('Email is already registered')
    expect(screen.getByRole('heading', { name: 'Create an account' })).toBeInTheDocument()
    expect(authApi.login).not.toHaveBeenCalled()
  })

  it('shows field errors from the backend under the matching box', async () => {
    authApi.register.mockRejectedValue(
      apiError(400, {
        message: 'Validation failed',
        validationErrors: {
          email: 'must be a well-formed email address',
          emailOrPhoneProvided: 'Provide an email or a phone number',
        },
      }),
    )
    const { user } = renderApp('/register')

    await type(user, EMAIL, 'not-an-email')
    await type(user, PASSWORD, 'TestPass123')
    await type(user, CONFIRM, 'TestPass123')
    await submit(user)

    expect(await screen.findByText('must be a well-formed email address')).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Provide an email or a phone number')
  })

  it('shows an error and lets the user try again when the request times out', async () => {
    // A timeout has no response at all, just an error code.
    authApi.register.mockRejectedValue({ code: 'ECONNABORTED', message: 'timeout of 15000ms exceeded' })
    const { user } = renderApp('/register')

    await type(user, EMAIL, 'new@example.com')
    await type(user, PASSWORD, 'TestPass123')
    await type(user, CONFIRM, 'TestPass123')
    await submit(user)

    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach the server')
    expect(screen.getByRole('button', { name: 'Create account' })).toBeEnabled()
  })

  it('links back to the login page', async () => {
    const { user } = renderApp('/register')

    await user.click(screen.getByRole('link', { name: 'Log in' }))

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })
})