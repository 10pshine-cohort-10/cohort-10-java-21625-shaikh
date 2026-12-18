import { useState } from 'react'
import { Link } from 'react-router'
import { toApiError } from '../api/errors.js'
import { useAuth } from '../auth/useAuth.js'
import './AuthForm.css'

const PHONE_PATTERN = /^\+?[0-9]{7,15}$/
const BCRYPT_MAX_BYTES = 72
const FIELDS_WITH_OWN_MESSAGE = ['email', 'phone', 'password']

// Quick checks in the browser. The backend repeats them and has the final say.
function validate({ email, phone, password, confirmPassword }) {
  const errors = {}

  if (email.trim() === '' && phone.trim() === '') {
    errors.form = 'Enter an email, a phone number, or both.'
  }
  if (phone.trim() !== '' && !PHONE_PATTERN.test(phone.trim())) {
    errors.phone = 'Use 7 to 15 digits, with an optional + at the start.'
  }
  if (password.length < 8) {
    errors.password = 'Use at least 8 characters.'
  } else if (new TextEncoder().encode(password).length > BCRYPT_MAX_BYTES) {
    errors.password = 'Password is too long (72 bytes at most).'
  }
  if (confirmPassword !== password) {
    errors.confirmPassword = 'The two passwords do not match.'
  }

  return errors
}

// One labelled input with its error message underneath.
function Field({ id, label, error, ...inputProps }) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input id={id} name={id} aria-invalid={error ? 'true' : undefined} {...inputProps} />
      {error && <span className="field-error">{error}</span>}
    </div>
  )
}

export default function RegisterPage() {
  const { signUp } = useAuth()

  const [values, setValues] = useState({ email: '', phone: '', password: '', confirmPassword: '' })
  const [formError, setFormError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  function handleChange(event) {
    const { name, value } = event.target
    setValues((current) => ({ ...current, [name]: value }))
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setFormError('')
    setFieldErrors({})

    const { form, ...problems } = validate(values)
    if (form || Object.keys(problems).length > 0) {
      setFormError(form ?? '')
      setFieldErrors(problems)
      return
    }

    setSubmitting(true)
    try {
      // Creates the account and logs in. The route guard then moves us on.
      // The confirmation box is only for the browser and is never sent.
      await signUp({ email: values.email, phone: values.phone, password: values.password })
    } catch (error) {
      const apiError = toApiError(error)
      const otherMessages = Object.entries(apiError.fieldErrors)
        .filter(([field]) => !FIELDS_WITH_OWN_MESSAGE.includes(field))
        .map(([, message]) => message)
      const hasFieldErrors = Object.keys(apiError.fieldErrors).length > 0

      setFieldErrors(apiError.fieldErrors)
      setFormError(hasFieldErrors ? otherMessages.join(' ') : apiError.message)
      setSubmitting(false)
    }
  }

  return (
    <main className="page">
      <h1>Create an account</h1>

      <form className="auth-card" onSubmit={handleSubmit} noValidate>
        {formError && (
          <p className="form-error" role="alert">
            {formError}
          </p>
        )}

        <p>Give an email, a phone number, or both.</p>

        <Field
          id="email"
          label="Email"
          type="email"
          autoComplete="email"
          value={values.email}
          onChange={handleChange}
          error={fieldErrors.email}
        />

        <Field
          id="phone"
          label="Phone number"
          type="tel"
          autoComplete="tel"
          value={values.phone}
          onChange={handleChange}
          error={fieldErrors.phone}
        />

        <Field
          id="password"
          label="Password (8 or more characters)"
          type="password"
          autoComplete="new-password"
          value={values.password}
          onChange={handleChange}
          error={fieldErrors.password}
        />

        <Field
          id="confirmPassword"
          label="Confirm password"
          type="password"
          autoComplete="new-password"
          value={values.confirmPassword}
          onChange={handleChange}
          error={fieldErrors.confirmPassword}
        />

        <button className="primary-button" type="submit" disabled={submitting}>
          {submitting ? 'Creating account...' : 'Create account'}
        </button>
      </form>

      <p>
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </main>
  )
}