import { Link } from 'react-router-dom'

export default function Privacy() {
  return (
    <article className="card auth">
      <h1>Privacy notice</h1>
      <p>PawCare collects your name, email address, and mobile number to create and manage your account.</p>
      <p>Your password is stored only as a one-way hash. Authorized clinic administrators can view your account details.</p>
      <p>Your data is handled under the Data Privacy Act of 2012 (Republic Act 10173). You may view and correct
        your name and mobile number in your profile, and you may ask the clinic about your other data rights.</p>
      <p><Link to="/register">Back to registration</Link></p>
    </article>
  )
}
