import { useCallback, useEffect, useMemo, useState } from 'react'
import { clearAuth, readAuth, saveAuth } from '../api/authStore.js'
import { AuthContext } from './authContext.js'

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(readAuth)

  const logout = useCallback(() => {
    clearAuth()
    setAuth(null)
  }, [])

  const authenticate = useCallback((response) => {
    saveAuth(response)
    setAuth(response)
  }, [])

  useEffect(() => {
    window.addEventListener('krikbuzz:unauthorized', logout)
    return () => window.removeEventListener('krikbuzz:unauthorized', logout)
  }, [logout])

  const value = useMemo(() => ({
    auth,
    user: auth?.user ?? null,
    isAuthenticated: Boolean(auth?.accessToken),
    authenticate,
    logout,
  }), [auth, authenticate, logout])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
