import { useState } from 'react'
import { Navigate, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { HOME, ROLE_LABEL, useAuth } from '../auth.jsx'

const NAV = {
  OWNER: [['/owner', 'Dashboard'], ['/profile', 'My Profile']],
  VET: [['/vet', 'Dashboard'], ['/profile', 'My Profile']],
  ADMIN: [['/admin', 'Dashboard'], ['/admin/users', 'Manage Users'], ['/profile', 'My Profile']],
}

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState('')

  if (!user) return <Navigate to="/login" replace />

  async function handleLogout() {
    try {
      await logout()
      navigate('/login', { replace: true })
    } catch (e) {
      setError(`Logout failed: ${e.message}`)
    }
  }

  return (
    <>
      <header className="topbar">
        <strong>PawCare</strong>
        <nav>
          {NAV[user.role].map(([to, label]) => (
            <NavLink key={to} to={to} end={to === HOME[user.role]}>{label}</NavLink>
          ))}
        </nav>
        <span className="who">{user.fullName} · {ROLE_LABEL[user.role]}</span>
        <button type="button" onClick={handleLogout}>Log out</button>
      </header>
      <main>
        {error && <p className="alert" role="alert">{error}</p>}
        <Outlet />
      </main>
    </>
  )
}
