import { createContext, useContext, useEffect, useState } from 'react'
import api from './api'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)      // {id, fullName, email, role} or null
  const [loading, setLoading] = useState(true)

  const refresh = () =>
    api.get('/auth/me').then(r => setUser(r.data)).catch(() => setUser(null)).finally(() => setLoading(false))

  useEffect(() => { refresh() }, [])

  const login = async (email, password) => {
    await api.post('/auth/login', new URLSearchParams({ email, password })) // form login
    await refresh()
  }
  const logout = async () => { await api.post('/auth/logout'); setUser(null) }

  return <AuthContext.Provider value={{ user, loading, login, logout }}>{children}</AuthContext.Provider>
}
