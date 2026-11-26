import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../auth.jsx'
import Field from '../components/Field.jsx'
import { useForm } from '../useForm.js'

export default function Login() {
  const { login } = useAuth()
  const { state } = useLocation()
  // After login, GuestOnly redirects to the dashboard for the user's role.
  const form = useForm(
    { email: '', password: '' },
    (v) => ({
      email: v.email.trim() ? '' : 'Email is required.',
      password: v.password ? '' : 'Password is required.',
    }),
    (v) => login(v.email.trim(), v.password),
  )

  return (
    <form className="card auth" onSubmit={form.onSubmit} noValidate>
      <h1>Log in to PawCare</h1>
      {state?.registered && <p className="success">Account created. You can now log in.</p>}
      {form.message && <p className="alert" role="alert">{form.message}</p>}
      <Field label="Email" type="email" autoComplete="email" {...form.bind('email')} />
      <Field label="Password" type="password" autoComplete="current-password" {...form.bind('password')} />
      <button disabled={form.busy}>{form.busy ? 'Logging in…' : 'Log in'}</button>
      <p>New pet owner? <Link to="/register">Create an account</Link></p>
    </form>
  )
}
