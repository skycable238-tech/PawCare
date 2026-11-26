import { Link } from 'react-router-dom'

export const Forbidden = () => (
  <section className="card">
    <h1>Access denied</h1>
    <p>Your role does not allow you to open that page.</p>
    <Link to="/">Go to my dashboard</Link>
  </section>
)

export const NotFound = () => (
  <section className="card auth">
    <h1>Page not found</h1>
    <Link to="/">Go to the start page</Link>
  </section>
)
