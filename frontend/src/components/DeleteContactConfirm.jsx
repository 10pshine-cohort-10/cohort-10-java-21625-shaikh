import { useState } from 'react'
import { toApiError } from '../api/errors.js'

/**
 * The question "really delete this contact?". onConfirm returns a promise: when it fails, the
 * message is shown here and the question stays open. When it succeeds, the screen closes it.
 * Cancel comes first, so it is the button that gets the focus when the pop-up opens.
 */
export default function DeleteContactConfirm({ contactName, onConfirm, onCancel }) {
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState('')

  async function handleConfirm() {
    if (deleting) {
      return
    }
    setDeleting(true)
    setError('')
    try {
      await onConfirm()
    } catch (failure) {
      setError(toApiError(failure).message)
    } finally {
      setDeleting(false)
    }
  }

  return (
    <div>
      <p>{`Delete ${contactName}? Their emails and phone numbers are deleted too. This cannot be undone.`}</p>
      {error && (
        <p role="alert" className="confirm-error">
          {error}
        </p>
      )}
      <div className="confirm-actions">
        <button type="button" className="secondary-button" disabled={deleting} onClick={onCancel}>
          Cancel
        </button>
        <button type="button" className="danger-button" disabled={deleting} onClick={handleConfirm}>
          {deleting ? 'Deleting...' : 'Delete contact'}
        </button>
      </div>
    </div>
  )
}
