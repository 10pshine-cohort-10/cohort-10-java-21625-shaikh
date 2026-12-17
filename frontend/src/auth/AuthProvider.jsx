import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { AuthContext } from './AuthContext.js'
import * as authApi from '../api/authApi.js'
import {
  clearToken,
  getStoredToken,
  setUnauthorizedHandler,
  storeToken,
} from '../api/client.js'

export function AuthProvider({ children }) {
  // Start from the token saved in this tab, so a page refresh keeps you logged in.
  const [token, setToken] = useState(() => getStoredToken())

  // Every login, registration and logout moves this number forward. A login or registration
  // that finishes late checks it first, so an old attempt can never replace a newer session.
  const attemptRef = useRef(0)

  const signOut = useCallback(() => {
    attemptRef.current += 1
    clearToken()
    setToken(null)
  }, [])

  const commitSession = useCallback((attempt, newToken) => {
    if (attempt !== attemptRef.current) {
      return // an older attempt: ignore its result
    }
    storeToken(newToken)
    setToken(newToken)
  }, [])

  const signIn = useCallback(
    async (credentials) => {
      attemptRef.current += 1
      const attempt = attemptRef.current
      const { token: newToken } = await authApi.login(credentials)
      commitSession(attempt, newToken)
    },
    [commitSession],
  )

  // Registering already returns a token, so there is no second login request.
  const signUp = useCallback(
    async ({ email, phone, password }) => {
      attemptRef.current += 1
      const attempt = attemptRef.current
      const { token: newToken } = await authApi.register({ email, phone, password })
      commitSession(attempt, newToken)
    },
    [commitSession],
  )

  // If any protected call gets a 401 (expired or invalid token), log out automatically.
  useEffect(() => {
    setUnauthorizedHandler(signOut)
    return () => setUnauthorizedHandler(null)
  }, [signOut])

  const value = useMemo(
    () => ({ isAuthenticated: token !== null, signIn, signUp, signOut }),
    [token, signIn, signUp, signOut],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}