import { useId } from 'react'

export default function Field({ label, error, hint, children, ...input }) {
  const id = useId()
  const describedBy = error ? `${id}-error` : undefined
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {children
        ? <select id={id} aria-invalid={!!error} aria-describedby={describedBy} {...input}>{children}</select>
        : <input id={id} aria-invalid={!!error} aria-describedby={describedBy} {...input} />}
      {hint && !error && <small>{hint}</small>}
      {error && <small id={describedBy} className="error">{error}</small>}
    </div>
  )
}
