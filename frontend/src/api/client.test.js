import { AxiosError } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import client, {
  clearToken,
  getStoredToken,
  setUnauthorizedHandler,
  storeToken,
} from './client.js'

const realAdapter = client.defaults.adapter

// A pretend server: answers every request with the given status, and never touches the network.
function pretendServer(status) {
  const adapter = vi.fn(async (config) => {
    const response = { data: {}, status, statusText: '', headers: {}, config }
    if (status >= 400) {
      throw new AxiosError('Request failed', 'ERR_BAD_REQUEST', config, null, response)
    }
    return response
  })
  client.defaults.adapter = adapter
  return adapter
}

describe('token storage', () => {
  it('stores, reads and clears the token', () => {
    expect(getStoredToken()).toBeNull()

    storeToken('abc')
    expect(getStoredToken()).toBe('abc')

    clearToken()
    expect(getStoredToken()).toBeNull()
  })

  it('keeps the token in memory when the browser blocks storage', () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('blocked')
    })

    expect(getStoredToken()).toBeNull()
    expect(() => storeToken('abc')).not.toThrow()
    expect(getStoredToken()).toBe('abc')

    clearToken()
    expect(getStoredToken()).toBeNull()
  })
})

describe('API client', () => {
  beforeEach(() => {
    setUnauthorizedHandler(null)
  })

  afterEach(() => {
    client.defaults.adapter = realAdapter
    setUnauthorizedHandler(null)
  })

  it('sends the token as a Bearer header when one is stored', async () => {
    const adapter = pretendServer(200)
    storeToken('my-token')

    await client.get('/users/me')

    expect(adapter.mock.calls[0][0].headers.get('Authorization')).toBe('Bearer my-token')
  })

  it('still sends the token when the browser blocks storage', async () => {
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    const adapter = pretendServer(200)
    storeToken('my-token')

    await client.get('/users/me')

    expect(adapter.mock.calls[0][0].headers.get('Authorization')).toBe('Bearer my-token')
  })

  it('gives up on a request after a limited time instead of waiting forever', () => {
    expect(client.defaults.timeout).toBeGreaterThan(0)
    expect(client.defaults.timeout).toBeLessThanOrEqual(60000)
  })

  it('sends no Authorization header when nobody is logged in', async () => {
    const adapter = pretendServer(200)

    await client.get('/health')

    expect(adapter.mock.calls[0][0].headers.get('Authorization')).toBeFalsy()
  })

  it('runs the unauthorized handler when a protected call answers 401', async () => {
    const handler = vi.fn()
    setUnauthorizedHandler(handler)
    pretendServer(401)

    await expect(client.get('/users/me')).rejects.toMatchObject({ response: { status: 401 } })

    expect(handler).toHaveBeenCalledTimes(1)
  })

  it('leaves a 401 from login alone, because that only means a wrong password', async () => {
    const handler = vi.fn()
    setUnauthorizedHandler(handler)
    pretendServer(401)

    await expect(client.post('/auth/login', {})).rejects.toMatchObject({ response: { status: 401 } })

    expect(handler).not.toHaveBeenCalled()
  })

  it('does not treat other errors as a lost session', async () => {
    const handler = vi.fn()
    setUnauthorizedHandler(handler)
    pretendServer(404)

    await expect(client.get('/nothing-here')).rejects.toMatchObject({ response: { status: 404 } })

    expect(handler).not.toHaveBeenCalled()
  })
})