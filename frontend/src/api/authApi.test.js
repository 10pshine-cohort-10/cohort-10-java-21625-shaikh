import { beforeEach, describe, expect, it, vi } from 'vitest'
import client from './client.js'
import { login, register } from './authApi.js'

// The real client would call the network, so every method is replaced by a spy.
vi.mock('./client.js', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}))

const aSession = { token: 'fake-token-for-tests' }

describe('authApi.register', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('trims the email and phone, sends the password as typed and returns the reply', async () => {
    client.post.mockResolvedValue({ data: aSession })

    const result = await register({
      email: '  demo.user@example.com  ',
      phone: ' +1 555 0100 ',
      password: ' TestPass123 ',
    })

    expect(client.post).toHaveBeenCalledWith('/auth/register', {
      email: 'demo.user@example.com',
      phone: '+1 555 0100',
      password: ' TestPass123 ',
    })
    expect(result).toBe(aSession)
  })

  it('sends null for a box that is empty or only spaces', async () => {
    client.post.mockResolvedValue({ data: aSession })

    await register({ email: '', phone: '   ', password: 'TestPass123' })

    expect(client.post).toHaveBeenCalledWith('/auth/register', {
      email: null,
      phone: null,
      password: 'TestPass123',
    })
  })

  it('sends null for a box that was never filled in at all', async () => {
    client.post.mockResolvedValue({ data: aSession })

    await register({ password: 'TestPass123' })

    expect(client.post).toHaveBeenCalledWith('/auth/register', {
      email: null,
      phone: null,
      password: 'TestPass123',
    })
  })

  it('lets a failed request reach the caller so the screen can show the error', async () => {
    const failure = new Error('Request failed with status code 409')
    client.post.mockRejectedValue(failure)

    await expect(
      register({ email: 'demo.user@example.com', password: 'TestPass123' }),
    ).rejects.toBe(failure)
  })
})

describe('authApi.login', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('trims the identifier, sends the password as typed and returns the reply', async () => {
    client.post.mockResolvedValue({ data: aSession })

    const result = await login({ identifier: '  demo.user@example.com ', password: ' TestPass123 ' })

    expect(client.post).toHaveBeenCalledWith('/auth/login', {
      identifier: 'demo.user@example.com',
      password: ' TestPass123 ',
    })
    expect(result).toBe(aSession)
  })

  it('sends an empty text, not null, when no identifier was given', async () => {
    client.post.mockResolvedValue({ data: aSession })

    await login({ password: 'TestPass123' })

    expect(client.post).toHaveBeenCalledWith('/auth/login', {
      identifier: '',
      password: 'TestPass123',
    })
  })

  it('lets a failed request reach the caller so the screen can show the error', async () => {
    const failure = new Error('Request failed with status code 401')
    client.post.mockRejectedValue(failure)

    await expect(login({ identifier: 'demo.user@example.com', password: 'wrong-one' })).rejects.toBe(
      failure,
    )
  })
})