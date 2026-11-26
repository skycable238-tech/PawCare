import { useState } from 'react'

export const EMAIL = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+$/
export const MOBILE = /^(09\d{9}|\+639\d{9})$/

export function checkName(v) {
  if (!v.trim()) return 'Full name is required.'
  return v.trim().length > 100 ? 'Use 100 characters or fewer.' : ''
}
export function checkEmail(v) {
  if (!v.trim()) return 'Email is required.'
  return EMAIL.test(v.trim()) ? '' : 'Enter a valid email address.'
}
export function checkMobile(v) {
  if (!v) return 'Mobile number is required.'
  return MOBILE.test(v) ? '' : 'Use a Philippine mobile number, e.g. 09171234567.'
}
export function checkPassword(v) {
  const bytes = new TextEncoder().encode(v).length
  return v.length >= 8 && bytes <= 72 && /[A-Za-z]/.test(v) && /\d/.test(v)
    ? '' : 'Use 8 to 72 characters with at least one letter and one number.'
}

// Browser checks give quick feedback. The server repeats them and has the final say.
export function useForm(initial, validate, submit) {
  const [values, setValues] = useState(initial)
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  const bind = (name) => ({
    name,
    value: values[name],
    error: errors[name],
    onChange: (e) => setValues((v) => ({ ...v, [name]: e.target.value })),
  })

  async function onSubmit(event) {
    event.preventDefault()
    setMessage('')
    const found = Object.fromEntries(Object.entries(validate(values)).filter(([, v]) => v))
    setErrors(found)
    if (Object.keys(found).length) return
    setBusy(true)
    try {
      await submit(values, { reset: () => setValues(initial) })
    } catch (e) {
      setErrors(e.fieldErrors || {})
      setMessage(e.message)
    } finally {
      setBusy(false)
    }
  }

  return { values, setValues, errors, message, busy, bind, onSubmit }
}
