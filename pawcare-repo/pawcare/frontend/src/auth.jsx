import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, setSessionEndedHandler } from './api.js'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

export const HOME = { OWNER: '/owner', VET: '/vet', ADMIN: '/admin' }
export const ROLE_LABEL = { OWNER: 'Pet Owner', VET: 'Veterinarian', ADMIN: 'Clinic Admin' }

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    setSessionEndedHandler(() => setUser(null))
    api('/auth/me')
      .then(setUser)
      .catch((e) => { if (e.status !== 401) setError(e.message) })
      .finally(() => setLoading(false))
  }, [])

  const login = useCallback(async (email, password) => {
    const me = await api('/auth/login', { method: 'POST', body: { email, password } })
    setError('')
    setUser(me)
    return me
  }, [])

  // The user is cleared only after the server confirms the session has ended.
  const logout = useCallback(async () => {
    await api('/auth/logout', { method: 'POST' })
    setUser(null)
  }, [])

  return (
    <AuthContext.Provider value={{ user, setUser, loading, error, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}
