import { Navigate, Outlet } from 'react-router-dom'
import { HOME, useAuth } from '../auth.jsx'

// These guards control what is shown. The backend enforces the same rules on every request.
export function RequireRole({ roles }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (!roles.includes(user.role)) return <Navigate to="/forbidden" replace />
  return <Outlet />
}

export function GuestOnly() {
  const { user } = useAuth()
  return user ? <Navigate to={HOME[user.role]} replace /> : <Outlet />
}
