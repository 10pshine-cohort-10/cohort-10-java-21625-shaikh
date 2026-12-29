import { useState } from 'react'
import { toApiError } from '../api/errors.js'
import './ContactForm.css'

// These limits are the same ones the backend enforces.
const MAX_NAME_LENGTH = 100
const MAX_EMAIL_LENGTH = 254
const MAX_ROWS = 10
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+$/
const PHONE_PATTERN = /^\+?[0-9]{7,15}$/
const SIMPLE_FIELDS = ['firstName', 'lastName', 'title']

const EMAIL_LABELS = [
  ['WORK', 'Work'],
  ['PERSONAL', 'Personal'],
  ['OTHER', 'Other'],
]
const PHONE_LABELS = [
  ['WORK', 'Work'],
  ['HOME', 'Home'],
  ['PERSONAL', 'Personal'],
  ['OTHER', 'Other'],
]

// Every email or phone row gets its own key, so React keeps the right row when one is removed.
let lastRowKey = 0
function newKey() {
  lastRowKey += 1
  return lastRowKey
}
function emptyEmail() {
  return { key: newKey(), address: '', label: 'WORK' }
}
function emptyPhone() {
  return { key: newKey(), number: '', label: 'WORK' }
}
const NEW_ROW = { emails: emptyEmail, phones: emptyPhone }

function validate(values) {
  const errors = { emails: {}, phones: {} }

  const firstName = values.firstName.trim()
  if (firstName === '') {
    errors.firstName = 'Enter a first name.'
  } else if (firstName.length > MAX_NAME_LENGTH) {
    errors.firstName = `Use at most ${MAX_NAME_LENGTH} characters.`
  }

  const lastName = values.lastName.trim()
  if (lastName === '') {
    errors.lastName = 'Enter a last name.'
  } else if (lastName.length > MAX_NAME_LENGTH) {
    errors.lastName = `Use at most ${MAX_NAME_LENGTH} characters.`
  }

  if (values.title.trim().length > MAX_NAME_LENGTH) {
    errors.title = `Use at most ${MAX_NAME_LENGTH} characters.`
  }

  // An empty box is a row the user did not use, so it is not an error.
  for (const row of values.emails) {
    const address = row.address.trim()
    if (address === '') {
      continue
    }
    if (address.length > MAX_EMAIL_LENGTH) {
      errors.emails[row.key] = `Use at most ${MAX_EMAIL_LENGTH} characters.`
    } else if (!EMAIL_PATTERN.test(address)) {
      errors.emails[row.key] = 'Enter a valid email address.'
    }
  }
  for (const row of values.phones) {
    const number = row.number.trim()
    if (number !== '' && !PHONE_PATTERN.test(number)) {
      errors.phones[row.key] = 'Use 7 to 15 digits, with an optional + at the start.'
    }
  }
  return errors
}

function hasErrors(errors) {
  return (
    Boolean(errors.firstName || errors.lastName || errors.title) ||
    Object.keys(errors.emails).length > 0 ||
    Object.keys(errors.phones).length > 0
  )
}

// What is handed to the screen: the same values without the row keys.
function toPayload(values) {
  return {
    firstName: values.firstName.trim(),
    lastName: values.lastName.trim(),
    title: values.title.trim(),
    emails: values.emails.map(({ address, label }) => ({ address, label })),
    phones: values.phones.map(({ number, label }) => ({ number, label })),
  }
}

// A labelled box. When it has an error, the box is marked invalid and points to the error text,
// so a screen reader reads the message when the user reaches the box.
function TextField({ id, label, value, error, required, onChange }) {
  const errorId = `${id}-error`
  return (
    <div className="contact-form-field">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        value={value}
        required={required}
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={error ? errorId : undefined}
        onChange={(event) => onChange(event.target.value)}
      />
      {error && (
        <p id={errorId} className="contact-form-error">
          {error}
        </p>
      )}
    </div>
  )
}

function RowGroup({
  title,
  singular,
  field,
  inputType,
  placeholder,
  labelOptions,
  rows,
  rowErrors,
  onChange,
  onAdd,
  onRemove,
}) {
  return (
    <fieldset className="contact-form-group">
      <legend>{title}</legend>
      {rows.map((row, index) => {
        const name = `${singular} ${index + 1}`
        const error = rowErrors[row.key]
        const errorId = `contact-${field}-${row.key}-error`
        return (
          <div className="contact-form-row" key={row.key}>
            <input
              type={inputType}
              aria-label={name}
              placeholder={placeholder}
              value={row[field]}
              aria-invalid={error ? 'true' : undefined}
              aria-describedby={error ? errorId : undefined}
              onChange={(event) => onChange(row.key, { [field]: event.target.value })}
            />
            <select
              aria-label={`${name} label`}
              value={row.label}
              onChange={(event) => onChange(row.key, { label: event.target.value })}
            >
              {labelOptions.map(([value, text]) => (
                <option key={value} value={value}>
                  {text}
                </option>
              ))}
            </select>
            <button
              type="button"
              className="secondary-button"
              aria-label={`Remove ${name.toLowerCase()}`}
              onClick={() => onRemove(row.key)}
            >
              Remove
            </button>
            {error && (
              <p id={errorId} className="contact-form-error contact-form-row-error">
                {error}
              </p>
            )}
          </div>
        )
      })}
      <button
        type="button"
        className="secondary-button"
        disabled={rows.length >= MAX_ROWS}
        onClick={onAdd}
      >
        {`Add ${singular.toLowerCase()}`}
      </button>
    </fieldset>
  )
}

/**
 * The form for a contact, used for both creating and updating.
 * onSubmit gets the values and returns a promise: when it fails, the message is shown here
 * and the form stays open. When it succeeds, the screen decides what happens next.
 */
export default function ContactForm({ initialValues, submitLabel, onSubmit, onCancel }) {
  const [values, setValues] = useState(
    () =>
      initialValues ?? {
        firstName: '',
        lastName: '',
        title: '',
        emails: [emptyEmail()],
        phones: [emptyPhone()],
      },
  )
  const [errors, setErrors] = useState({ emails: {}, phones: {} })
  const [serverError, setServerError] = useState(null)
  const [saving, setSaving] = useState(false)

  function setField(name, value) {
    setValues((previous) => ({ ...previous, [name]: value }))
  }

  function changeRow(list, key, changes) {
    setValues((previous) => ({
      ...previous,
      [list]: previous[list].map((row) => (row.key === key ? { ...row, ...changes } : row)),
    }))
  }

  function addRow(list) {
    setValues((previous) => ({ ...previous, [list]: [...previous[list], NEW_ROW[list]()] }))
  }

  function removeRow(list, key) {
    setValues((previous) => ({
      ...previous,
      [list]: previous[list].filter((row) => row.key !== key),
    }))
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (saving) {
      return
    }
    const found = validate(values)
    setErrors(found)
    setServerError(null)
    if (hasErrors(found)) {
      return
    }

    setSaving(true)
    try {
      await onSubmit(toPayload(values))
    } catch (error) {
      setServerError(toApiError(error))
    } finally {
      setSaving(false)
    }
  }

  // The backend names the field in its answer. The three simple boxes show it under the box;
  // anything else is listed in the message at the top.
  const fieldErrors = serverError?.fieldErrors ?? {}
  const otherMessages = Object.entries(fieldErrors)
    .filter(([field]) => !SIMPLE_FIELDS.includes(field))
    .map(([, text]) => text)

  return (
    <form className="contact-form" onSubmit={handleSubmit} noValidate>
      {serverError && (
        <div className="contact-form-error" role="alert">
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

      <TextField
        id="contact-first-name"
        label="First name"
        value={values.firstName}
        error={errors.firstName ?? fieldErrors.firstName}
        required
        onChange={(value) => setField('firstName', value)}
      />

      <TextField
        id="contact-last-name"
        label="Last name"
        value={values.lastName}
        error={errors.lastName ?? fieldErrors.lastName}
        required
        onChange={(value) => setField('lastName', value)}
      />

      <TextField
        id="contact-title"
        label="Title (optional)"
        value={values.title}
        error={errors.title ?? fieldErrors.title}
        onChange={(value) => setField('title', value)}
      />

      <RowGroup
        title="Emails"
        singular="Email"
        field="address"
        inputType="email"
        placeholder="name@example.com"
        labelOptions={EMAIL_LABELS}
        rows={values.emails}
        rowErrors={errors.emails}
        onChange={(key, changes) => changeRow('emails', key, changes)}
        onAdd={() => addRow('emails')}
        onRemove={(key) => removeRow('emails', key)}
      />

      <RowGroup
        title="Phones"
        singular="Phone"
        field="number"
        inputType="tel"
        placeholder="+923001234567"
        labelOptions={PHONE_LABELS}
        rows={values.phones}
        rowErrors={errors.phones}
        onChange={(key, changes) => changeRow('phones', key, changes)}
        onAdd={() => addRow('phones')}
        onRemove={(key) => removeRow('phones', key)}
      />

      <div className="contact-form-actions">
        <button type="button" className="secondary-button" disabled={saving} onClick={onCancel}>
          Cancel
        </button>
        <button type="submit" disabled={saving}>
          {saving ? 'Saving...' : submitLabel}
        </button>
      </div>
    </form>
  )
}