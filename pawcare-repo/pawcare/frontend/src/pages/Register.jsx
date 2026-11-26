import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api.js'
import Field from '../components/Field.jsx'
import { checkEmail, checkMobile, checkName, checkPassword, useForm } from '../useForm.js'

export default function Register() {
  const navigate = useNavigate()
  const [consent, setConsent] = useState(false)
  const form = useForm(
    { fullName: '', email: '', mobileNumber: '', password: '', confirm: '' },
    (v) => ({
      fullName: checkName(v.fullName),
      email: checkEmail(v.email),
      mobileNumber: checkMobile(v.mobileNumber),
      password: checkPassword(v.password),
      confirm: v.confirm === v.password ? '' : 'Passwords do not match.',
      privacyConsent: consent ? '' : 'You must accept the privacy notice.',
    }),
    async ({ confirm, ...body }) => {
      await api('/auth/register', {
        method: 'POST',
        body: { ...body, email: body.email.trim(), privacyConsent: consent },
      })
      navigate('/login', { state: { registered: true } })
    },
  )

  return (
    <form className="card auth" onSubmit={form.onSubmit} noValidate>
      <h1>Create a pet owner account</h1>
      {form.message && <p className="alert" role="alert">{form.message}</p>}
      <Field label="Full name" autoComplete="name" {...form.bind('fullName')} />
      <Field label="Email" type="email" autoComplete="email" {...form.bind('email')} />
      <Field label="Mobile number" inputMode="tel" placeholder="09171234567" {...form.bind('mobileNumber')} />
      <Field label="Password" type="password" autoComplete="new-password"
        hint="8 or more characters, with a letter and a number." {...form.bind('password')} />
      <Field label="Confirm password" type="password" autoComplete="new-password" {...form.bind('confirm')} />
      <label className="check">
        <input type="checkbox" checked={consent} onChange={(e) => setConsent(e.target.checked)} />
        <span>I agree to the <Link to="/privacy" target="_blank">privacy notice</Link>.</span>
      </label>
      {form.errors.privacyConsent && <small className="error">{form.errors.privacyConsent}</small>}
      <button disabled={form.busy}>{form.busy ? 'Creating account…' : 'Register'}</button>
      <p>Already registered? <Link to="/login">Log in</Link></p>
    </form>
  )
}
