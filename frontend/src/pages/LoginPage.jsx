import { useState } from 'react'
import { Link } from 'react-router'
import { toApiError } from '../api/errors.js'
import { useAuth } from '../auth/useAuth.js'
import './AuthForm.css'

export default function LoginPage() {
  const { signIn } = useAuth()

  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const [formError, setFormError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault() // stop the browser from reloading the page
    setFormError('')
    setFieldErrors({})

    if (identifier.trim() === '' || password === '') {
      setFormError('Enter your email or phone number and your password.')
      return
    }

    setSubmitting(true)
    try {
      // On success the app becomes "logged in" and the route guard moves us on.
      await signIn({ identifier, password })
    } catch (error) {
      const apiError = toApiError(error)
      setFormError(apiError.message)
      setFieldErrors(apiError.fieldErrors)
      setSubmitting(false)
    }
  }

  return (
    <main className="page">
      <h1>Log in</h1>

      <form className="auth-card" onSubmit={handleSubmit} noValidate>
        {formError && (
          <p className="form-error" role="alert">
            {formError}
          </p>
        )}

        <div className="field">
          <label htmlFor="identifier">Email or phone number</label>
          <input
            id="identifier"
            name="identifier"
            type="text"
            autoComplete="username"
            value={identifier}
            onChange={(event) => setIdentifier(event.target.value)}
          />
          {fieldErrors.identifier && <span className="field-error">{fieldErrors.identifier}</span>}
        </div>

        <div className="field">
          <label htmlFor="password">Password</label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
          {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
        </div>

        <button className="primary-button" type="submit" disabled={submitting}>
          {submitting ? 'Logging in...' : 'Log in'}
        </button>
      </form>

      <p>
        No account yet? <Link to="/register">Register</Link>
      </p>
    </main>
  )
}