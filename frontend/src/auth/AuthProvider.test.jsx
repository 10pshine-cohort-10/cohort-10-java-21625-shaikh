import { act, renderHook } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as authApi from '../api/authApi.js'
import { AuthProvider } from './AuthProvider.jsx'
import { useAuth } from './useAuth.js'

vi.mock('../api/authApi.js')

function wrapper({ children }) {
  return <AuthProvider>{children}</AuthProvider>
}

// A login whose answer we release by hand, to control which attempt finishes first.
function slowAnswer() {
  let finish
  const promise = new Promise((resolve) => {
    finish = resolve
  })
  return { promise, finish }
}

describe('AuthProvider', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('starts logged out and logs in with the token the backend returns', async () => {
    authApi.login.mockResolvedValue({ token: 'abc' })
    const { result } = renderHook(() => useAuth(), { wrapper })
    expect(result.current.isAuthenticated).toBe(false)

    await act(async () => {
      await result.current.signIn({ identifier: 'a@example.com', password: 'TestPass123' })
    })

    expect(result.current.isAuthenticated).toBe(true)
    expect(sessionStorage.getItem('cms.token')).toBe('abc')
  })

  it('starts logged in when a token is already saved in this tab', () => {
    sessionStorage.setItem('cms.token', 'saved-token')

    const { result } = renderHook(() => useAuth(), { wrapper })

    expect(result.current.isAuthenticated).toBe(true)
  })

  it('registers and logs in with the token from registration, without a second request', async () => {
    authApi.register.mockResolvedValue({ token: 'registered-token' })
    const { result } = renderHook(() => useAuth(), { wrapper })

    await act(async () => {
      await result.current.signUp({ email: 'new@example.com', phone: '', password: 'TestPass123' })
    })

    expect(result.current.isAuthenticated).toBe(true)
    expect(sessionStorage.getItem('cms.token')).toBe('registered-token')
    expect(authApi.login).not.toHaveBeenCalled()
  })

  it('stays logged out and passes the error on when registration fails', async () => {
    authApi.register.mockRejectedValue(new Error('conflict'))
    const { result } = renderHook(() => useAuth(), { wrapper })

    await act(async () => {
      await expect(
        result.current.signUp({ email: 'taken@example.com', phone: '', password: 'TestPass123' }),
      ).rejects.toThrow('conflict')
    })

    expect(result.current.isAuthenticated).toBe(false)
    expect(sessionStorage.getItem('cms.token')).toBeNull()
  })

  it('ignores an older login that finishes after a newer one', async () => {
    const older = slowAnswer()
    authApi.login
      .mockReturnValueOnce(older.promise)
      .mockResolvedValueOnce({ token: 'newer-token' })
    const { result } = renderHook(() => useAuth(), { wrapper })

    let olderAttempt
    act(() => {
      olderAttempt = result.current.signIn({ identifier: 'old@example.com', password: 'TestPass123' })
    })
    await act(async () => {
      await result.current.signIn({ identifier: 'new@example.com', password: 'TestPass123' })
    })
    expect(sessionStorage.getItem('cms.token')).toBe('newer-token')

    await act(async () => {
      older.finish({ token: 'older-token' })
      await olderAttempt
    })

    expect(sessionStorage.getItem('cms.token')).toBe('newer-token')
    expect(result.current.isAuthenticated).toBe(true)
  })

  it('ignores a login that finishes after the user has logged out', async () => {
    const pending = slowAnswer()
    authApi.login.mockReturnValueOnce(pending.promise)
    const { result } = renderHook(() => useAuth(), { wrapper })

    let attempt
    act(() => {
      attempt = result.current.signIn({ identifier: 'a@example.com', password: 'TestPass123' })
    })
    act(() => {
      result.current.signOut()
    })
    await act(async () => {
      pending.finish({ token: 'late-token' })
      await attempt
    })

    expect(result.current.isAuthenticated).toBe(false)
    expect(sessionStorage.getItem('cms.token')).toBeNull()
  })

  it('logs out: forgets the token', async () => {
    authApi.login.mockResolvedValue({ token: 'abc' })
    const { result } = renderHook(() => useAuth(), { wrapper })
    await act(async () => {
      await result.current.signIn({ identifier: 'a@example.com', password: 'TestPass123' })
    })

    act(() => {
      result.current.signOut()
    })

    expect(result.current.isAuthenticated).toBe(false)
    expect(sessionStorage.getItem('cms.token')).toBeNull()
  })
})