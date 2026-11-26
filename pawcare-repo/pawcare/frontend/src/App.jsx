import { Navigate, Route, Routes } from 'react-router-dom'
import { HOME, useAuth } from './auth.jsx'
import Layout from './components/Layout.jsx'
import { GuestOnly, RequireRole } from './components/guards.jsx'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import Privacy from './pages/Privacy.jsx'
import { AdminDashboard, OwnerDashboard, VetDashboard } from './pages/Dashboards.jsx'
import AdminUsers from './pages/AdminUsers.jsx'
import Profile from './pages/Profile.jsx'
import { Forbidden, NotFound } from './pages/Errors.jsx'

function Root() {
  const { user } = useAuth()
  return <Navigate to={user ? HOME[user.role] : '/login'} replace />
}

export default function App() {
  const { loading, error } = useAuth()
  if (loading) return <p className="center">Loading…</p>

  return (
    <>
      {error && <p className="alert" role="alert">{error}</p>}
      <Routes>
        <Route path="/" element={<Root />} />
        <Route path="/privacy" element={<Privacy />} />
        <Route element={<GuestOnly />}>
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
        </Route>
        <Route element={<Layout />}>
          <Route element={<RequireRole roles={['OWNER']} />}>
            <Route path="/owner" element={<OwnerDashboard />} />
          </Route>
          <Route element={<RequireRole roles={['VET']} />}>
            <Route path="/vet" element={<VetDashboard />} />
          </Route>
          <Route element={<RequireRole roles={['ADMIN']} />}>
            <Route path="/admin" element={<AdminDashboard />} />
            <Route path="/admin/users" element={<AdminUsers />} />
          </Route>
          <Route element={<RequireRole roles={['OWNER', 'VET', 'ADMIN']} />}>
            <Route path="/profile" element={<Profile />} />
          </Route>
          <Route path="/forbidden" element={<Forbidden />} />
        </Route>
        <Route path="*" element={<NotFound />} />
      </Routes>
    </>
  )
}
