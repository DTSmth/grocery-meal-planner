import React, { createContext, useContext, useState, useCallback } from 'react'
import { authApi } from '../api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('token'))
  const [user, setUser] = useState(() => {
    const stored = localStorage.getItem('user')
    return stored ? JSON.parse(stored) : null
  })

  const login = useCallback(async (email, password) => {
    const data = await authApi.login({ email, password })
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify({ email: data.email, displayName: data.displayName }))
    setToken(data.token)
    setUser({ email: data.email, displayName: data.displayName })
  }, [])

  const register = useCallback(async (email, password, displayName) => {
    const data = await authApi.register({ email, password, displayName })
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify({ email: data.email, displayName: data.displayName }))
    setToken(data.token)
    setUser({ email: data.email, displayName: data.displayName })
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    setToken(null)
    setUser(null)
  }, [])

  const updateToken = useCallback((newToken) => {
    localStorage.setItem('token', newToken)
    setToken(newToken)
  }, [])

  return React.createElement(
    AuthContext.Provider,
    { value: { token, user, login, register, logout, updateToken, isAuthenticated: !!token } },
    children
  )
}

export const useAuth = () => useContext(AuthContext)
