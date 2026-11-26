import { useState } from 'react'
import { api } from '../api.js'
import { ROLE_LABEL, useAuth } from '../auth.jsx'
import Field from '../components/Field.jsx'
import { checkMobile, checkName, checkPassword, useForm } from '../useForm.js'

export default function Profile() {
  const { user, setUser } = useAuth()
  const [saved, setSaved] = useState('')

  const details = useForm(
    { fullName: user.fullName, mobileNumber: user.mobileNumber },
    (v) => ({ fullName: checkName(v.fullName), mobileNumber: checkMobile(v.mobileNumber) }),
    async (v) => {
      setSaved('')
      const updated = await api('/profile', { method: 'PUT', body: v })
      setUser(updated)
      details.setValues({ fullName: updated.fullName, mobileNumber: updated.mobileNumber })
      setSaved('Profile saved.')
    },
  )

  const password = useForm(
    { currentPassword: '', newPassword: '', confirm: '' },
    (v) => ({
      currentPassword: v.currentPassword ? '' : 'Current password is required.',
      newPassword: checkPassword(v.newPassword),
      confirm: v.confirm === v.newPassword ? '' : 'Passwords do not match.',
    }),
    async ({ currentPassword, newPassword }, { reset }) => {
      setSaved('')
      setUser(await api('/profile/password', { method: 'PUT', body: { currentPassword, newPassword } }))
      reset()
      setSaved('Password changed. Other sessions were logged out.')
    },
  )

  return (
    <section>
      <h1>My Profile</h1>
      {saved && <p className="success" role="status">{saved}</p>}
      <form className="card" onSubmit={details.onSubmit} noValidate>
        <h2>Account details</h2>
        <p>{user.email} · {ROLE_LABEL[user.role]}</p>
        {details.message && <p className="alert" role="alert">{details.message}</p>}
        <Field label="Full name" {...details.bind('fullName')} />
        <Field label="Mobile number" {...details.bind('mobileNumber')} />
        <button disabled={details.busy}>Save changes</button>
      </form>
      <form className="card" onSubmit={password.onSubmit} noValidate>
        <h2>Change password</h2>
        {password.message && <p className="alert" role="alert">{password.message}</p>}
        <Field label="Current password" type="password" autoComplete="current-password" {...password.bind('currentPassword')} />
        <Field label="New password" type="password" autoComplete="new-password" {...password.bind('newPassword')} />
        <Field label="Confirm new password" type="password" autoComplete="new-password" {...password.bind('confirm')} />
        <button disabled={password.busy}>Change password</button>
      </form>
    </section>
  )
}
