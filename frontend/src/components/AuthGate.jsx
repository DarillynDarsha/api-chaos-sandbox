import { useState } from 'react'

import App from '../App'
import Login from '../pages/Login'

import {
  clearAuthSession,
  getAuthToken,
  getCurrentUser,
} from '../services/api'

function AuthGate() {
  const [authenticated, setAuthenticated] = useState(
    () => Boolean(getAuthToken()),
  )

  const [user, setUser] = useState(getCurrentUser)

  const handleAuthenticated = (authResponse) => {
    setUser({
      userId: authResponse.userId,
      fullName: authResponse.fullName,
      email: authResponse.email,
    })

    setAuthenticated(true)
  }

  const handleLogout = () => {
    clearAuthSession()
    setUser(null)
    setAuthenticated(false)
  }

  if (!authenticated) {
    return <Login onAuthenticated={handleAuthenticated} />
  }

  return (
    <App
      user={user}
      onLogout={handleLogout}
    />
  )
}

export default AuthGate
