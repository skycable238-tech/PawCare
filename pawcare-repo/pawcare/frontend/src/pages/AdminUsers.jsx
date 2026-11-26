import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import { ROLE_LABEL, useAuth } from '../auth.jsx'
import Field from '../components/Field.jsx'
import { checkEmail, checkMobile, checkName, checkPassword, useForm } from '../useForm.js'

const roleOptions = Object.entries(ROLE_LABEL).map(([value, label]) => (
  <option key={value} value={value}>{label}</option>
))

function CreateUser({ onCreated }) {
  const form = useForm(
    { fullName: '', email: '', mobileNumber: '', password: '', role: 'VET' },
    (v) => ({
      fullName: checkName(v.fullName), email: checkEmail(v.email),
      mobileNumber: checkMobile(v.mobileNumber), password: checkPassword(v.password),
    }),
    async (v, { reset }) => {
      const created = await api('/admin/users', { method: 'POST', body: { ...v, email: v.email.trim() } })
      reset()
      onCreated(`Account created for ${created.email}.`)
    },
  )
  return (
    <form className="card" onSubmit={form.onSubmit} noValidate>
      <h2>Create account</h2>
      {form.message && <p className="alert" role="alert">{form.message}</p>}
      <div className="grid">
        <Field label="Full name" autoComplete="off" {...form.bind('fullName')} />
        <Field label="Email" type="email" autoComplete="off" {...form.bind('email')} />
        <Field label="Mobile number" autoComplete="off" {...form.bind('mobileNumber')} />
        <Field label="Initial password" type="password" autoComplete="new-password" {...form.bind('password')} />
        <Field label="Role" {...form.bind('role')}>{roleOptions}</Field>
      </div>
      <button disabled={form.busy}>Create account</button>
    </form>
  )
}

function EditUser({ target, isSelf, onSaved, onCancel }) {
  const form = useForm(
    { fullName: target.fullName, mobileNumber: target.mobileNumber, role: target.role, status: target.status },
    (v) => ({ fullName: checkName(v.fullName), mobileNumber: checkMobile(v.mobileNumber) }),
    async (v) => {
      await api(`/admin/users/${encodeURIComponent(target.userId)}`, { method: 'PUT', body: v })
      onSaved(`Saved ${target.email}.`)
    },
  )
  return (
    <form className="card" onSubmit={form.onSubmit} noValidate>
      <h2>Edit {target.email}</h2>
      {form.message && <p className="alert" role="alert">{form.message}</p>}
      <div className="grid">
        <Field label="Full name" {...form.bind('fullName')} />
        <Field label="Mobile number" {...form.bind('mobileNumber')} />
        <Field label="Role" disabled={isSelf} {...form.bind('role')}>{roleOptions}</Field>
        <Field label="Status" disabled={isSelf} {...form.bind('status')}>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Deactivated</option>
        </Field>
      </div>
      {isSelf && <p>You cannot change your own role or status.</p>}
      <button disabled={form.busy}>Save</button>{' '}
      <button type="button" className="secondary" onClick={onCancel}>Cancel</button>
    </form>
  )
}

export default function AdminUsers() {
  const { user: me, setUser } = useAuth()
  const [users, setUsers] = useState(null)
  const [editing, setEditing] = useState(null)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  const load = useCallback(() => api('/admin/users')
    .then((list) => {
      setUsers(list)
      setError('')
      const self = list.find((u) => u.userId === me.userId)
      if (self && self.fullName !== me.fullName) setUser(self)
    })
    .catch((e) => setError(e.message)), [me, setUser])

  useEffect(() => { load() }, [load])

  const done = (text) => { setNotice(text); setEditing(null); load() }

  return (
    <section>
      <h1>Manage Users</h1>
      {notice && <p className="success" role="status">{notice}</p>}
      {error && <p className="alert" role="alert">{error}</p>}
      <CreateUser onCreated={done} />
      {editing && (
        <EditUser key={editing.userId} target={editing} isSelf={editing.userId === me.userId}
          onSaved={done} onCancel={() => setEditing(null)} />
      )}
      <div className="card table">
        <table>
          <thead><tr><th>Name</th><th>Email</th><th>Mobile</th><th>Role</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {users?.map((u) => (
              <tr key={u.userId}>
                <td>{u.fullName}</td><td>{u.email}</td><td>{u.mobileNumber}</td>
                <td>{ROLE_LABEL[u.role]}</td>
                <td>{u.status === 'ACTIVE' ? 'Active' : 'Deactivated'}</td>
                <td><button type="button" className="secondary"
                  onClick={() => { setNotice(''); setEditing(u) }}>Edit</button></td>
              </tr>
            ))}
          </tbody>
        </table>
        {!users && !error && <p>Loading…</p>}
      </div>
    </section>
  )
}
