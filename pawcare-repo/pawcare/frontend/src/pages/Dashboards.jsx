import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api.js'

function useDashboard(path) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => {
    api(path).then(setData).catch((e) => setError(e.message))
  }, [path])
  return { data, error }
}

function Dashboard({ title, path, children }) {
  const { data, error } = useDashboard(path)
  return (
    <section>
      <h1>{title}</h1>
      {error && <p className="alert" role="alert">{error}</p>}
      {!data && !error && <p>Loading…</p>}
      {data && children(data)}
    </section>
  )
}

const date = (iso) => new Date(iso).toLocaleDateString('en-PH', { dateStyle: 'long' })

function AccountCard({ data, sinceLabel, since }) {
  return (
    <div className="card">
      <h2>Welcome, {data.fullName}</h2>
      <dl>
        <dt>Email</dt><dd>{data.email}</dd>
        <dt>Mobile</dt><dd>{data.mobileNumber}</dd>
        <dt>{sinceLabel}</dt><dd>{date(since)}</dd>
      </dl>
      <p><Link to="/profile">Edit profile or change password</Link></p>
    </div>
  )
}

export const OwnerDashboard = () => (
  <Dashboard title="Pet Owner Dashboard" path="/owner/dashboard">
    {(d) => <AccountCard data={d} sinceLabel="Member since" since={d.memberSince} />}
  </Dashboard>
)

export const VetDashboard = () => (
  <Dashboard title="Veterinarian Dashboard" path="/vet/dashboard">
    {(d) => <AccountCard data={d} sinceLabel="Staff since" since={d.staffSince} />}
  </Dashboard>
)

export const AdminDashboard = () => (
  <Dashboard title="Clinic Admin Dashboard" path="/admin/dashboard">
    {(d) => (
      <>
        <div className="stats">
          {[['All accounts', d.totalUsers], ['Pet owners', d.owners], ['Veterinarians', d.vets],
            ['Admins', d.admins], ['Deactivated', d.inactive]].map(([label, value]) => (
              <div className="card stat" key={label}><b>{value}</b><span>{label}</span></div>
          ))}
        </div>
        <p><Link to="/admin/users">Manage user accounts</Link></p>
      </>
    )}
  </Dashboard>
)
