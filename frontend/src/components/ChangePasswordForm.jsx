import { useState } from 'react'
import { toApiError } from '../api/errors.js'
import './ChangePasswordForm.css'

// These limits are the same ones the backend enforces.
const MIN_LENGTH = 8
const MAX_LENGTH = 72
const MAX_BYTES = 72 // BCrypt only reads the first 72 bytes

const EMPTY_VALUES = { currentPassword: '', newPassword: '', confirmPassword: '' }

function validate(values) {
  const errors = {}

  if (values.currentPassword === '') {
    errors.currentPassword = 'Enter your current password.'
  }

  const next = values.newPassword
  if (next === '') {
    errors.newPassword = 'Enter a new password.'
  } else if (next.length < MIN_LENGTH || next.length > MAX_LENGTH) {
    errors.newPassword = `Use ${MIN_LENGTH} to ${MAX_LENGTH} characters.`
  } else if (new TextEncoder().encode(next).length > MAX_BYTES) {
    errors.newPassword = `Use at most ${MAX_BYTES} bytes (some characters count as more than one).`
  } else if (next === values.currentPassword) {
    errors.newPassword = 'Choose a password that is different from the current one.'
  }

  if (values.confirmPassword !== next) {
    errors.confirmPassword = 'The passwords do not match.'
  }
  return errors
}

// A labelled password box. With an error, the box is marked invalid and points to the error
// text, so a screen reader reads the message when the user reaches the box.
function PasswordField({ id, label, value, error, autoComplete, onChange }) {
  const errorId = `${id}-error`
  return (
    <div className="password-form-field">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        type="password"
        value={value}
        autoComplete={autoComplete}
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={error ? errorId : undefined}
        onChange={(event) => onChange(event.target.value)}
      />
      {error && (
        <p id={errorId} className="password-form-error">
          {error}
        </p>
      )}
    </div>
  )
}

/**
 * The form for changing the logged-in user's password.
 * onSubmit gets { currentPassword, newPassword } and returns a promise: when it fails, the
 * message is shown here and the form stays open. When it succeeds, the screen decides what
 * happens next. The confirmation box is only checked here and is never sent anywhere.
 */
export default function ChangePasswordForm({ onSubmit, onCancel }) {
  const [values, setValues] = useState(EMPTY_VALUES)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState(null)
  const [saving, setSaving] = useState(false)

  function setField(name, value) {
    setValues((previous) => ({ ...previous, [name]: value }))
  }

  function handleReset() {
    setValues(EMPTY_VALUES)
    setErrors({})
    setServerError(null)
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (saving) {
      return
    }
    const found = validate(values)
    setErrors(found)
    setServerError(null)
    if (Object.keys(found).length > 0) {
      return
    }

    setSaving(true)
    try {
      await onSubmit({
        currentPassword: values.currentPassword,
        newPassword: values.newPassword,
      })
    } catch (error) {
      setServerError(toApiError(error))
    } finally {
      setSaving(false)
    }
  }

  // The backend names the field in its answer. The two password boxes show it under the box;
  // anything else is listed in the message at the top.
  const fieldErrors = serverError?.fieldErrors ?? {}
  const otherMessages = Object.entries(fieldErrors)
    .filter(([field]) => field !== 'currentPassword' && field !== 'newPassword')
    .map(([, text]) => text)

  return (
    <form className="password-form" onSubmit={handleSubmit} noValidate>
      {serverError && (
        <div className="password-form-error" role="alert">
          <p>{serverError.message}</p>
          {otherMessages.length > 0 && (
            <ul>
              {otherMessages.map((text) => (
                <li key={text}>{text}</li>
              ))}
            </ul>
          )}
        </div>
      )}

      <PasswordField
        id="change-password-current"
        label="Current password"
        value={values.currentPassword}
        error={errors.currentPassword ?? fieldErrors.currentPassword}
        autoComplete="current-password"
        onChange={(value) => setField('currentPassword', value)}
      />

      <PasswordField
        id="change-password-new"
        label="New password"
        value={values.newPassword}
        error={errors.newPassword ?? fieldErrors.newPassword}
        autoComplete="new-password"
        onChange={(value) => setField('newPassword', value)}
      />

      <PasswordField
        id="change-password-confirm"
        label="Confirm new password"
        value={values.confirmPassword}
        error={errors.confirmPassword}
        autoComplete="new-password"
        onChange={(value) => setField('confirmPassword', value)}
      />

      <div className="password-form-actions">
        <button type="button" className="secondary-button" disabled={saving} onClick={onCancel}>
          Cancel
        </button>
        <button type="button" className="secondary-button" disabled={saving} onClick={handleReset}>
          Reset
        </button>
        <button type="submit" disabled={saving}>
          {saving ? 'Saving...' : 'Change password'}
        </button>
      </div>
    </form>
  )
}