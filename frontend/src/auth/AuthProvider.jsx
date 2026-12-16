import { useCallback, useEffect, useMemo, useState } from 'react'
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

  const signOut = useCallback(() => {
    clearToken()
    setToken(null)
  }, [])

  const signIn = useCallback(async (credentials) => {
    const { token: newToken } = await authApi.login(credentials)
    storeToken(newToken)
    setToken(newToken)
  }, [])

  // Registering creates the account, then logs in with the same details.
  const signUp = useCallback(
    async ({ email, phone, password }) => {
      await authApi.register({ email, phone, password })
      await signIn({ identifier: email?.trim() || phone?.trim(), password })
    },
    [signIn],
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