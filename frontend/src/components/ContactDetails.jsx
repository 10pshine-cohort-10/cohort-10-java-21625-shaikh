import { useEffect, useState } from 'react'
import { getContact } from '../api/contactsApi.js'
import { toApiError } from '../api/errors.js'
import './ContactDetails.css'

const LABEL_TEXT = { WORK: 'Work', HOME: 'Home', PERSONAL: 'Personal', OTHER: 'Other' }

/**
 * Everything about one contact. It asks the backend for the contact itself, so it shows
 * every email and phone and the latest values. Edit and Delete hand that contact back to the
 * screen, which opens the matching pop-up.
 */
export default function ContactDetails({ contactId, onEdit, onDelete, onClose }) {
  const [state, setState] = useState({ status: 'loading', contact: null, message: '' })

  useEffect(() => {
    // Ignore an answer that arrives after the pop-up was closed or changed.
    let ignore = false
    getContact(contactId)
      .then((contact) => {
        if (!ignore) {
          setState({ status: 'ready', contact, message: '' })
        }
      })
      .catch((error) => {
        if (!ignore) {
          setState({ status: 'error', contact: null, message: toApiError(error).message })
        }
      })
    return () => {
      ignore = true
    }
  }, [contactId])

  const { status, contact, message } = state

  return (
    <div>
      {status === 'loading' && <p role="status">Loading contact...</p>}
      {status === 'error' && (
        <p role="alert" className="details-error">
          {message}
        </p>
      )}

      {status === 'ready' && (
        <>
          <p className="details-name">{`${contact.firstName} ${contact.lastName}`}</p>
          {contact.title && <p className="details-title">{contact.title}</p>}

          <h3>Emails</h3>
          {contact.emails.length === 0 ? (
            <p>No emails.</p>
          ) : (
            <ul className="details-list">
              {contact.emails.map((email) => (
                <li key={email.id}>{`${email.address} (${LABEL_TEXT[email.label] ?? email.label})`}</li>
              ))}
            </ul>
          )}

          <h3>Phones</h3>
          {contact.phones.length === 0 ? (
            <p>No phones.</p>
          ) : (
            <ul className="details-list">
              {contact.phones.map((phone) => (
                <li key={phone.id}>{`${phone.number} (${LABEL_TEXT[phone.label] ?? phone.label})`}</li>
              ))}
            </ul>
          )}
        </>
      )}

      <div className="details-actions">
        {status === 'ready' && (
          <>
            <button type="button" className="secondary-button" onClick={() => onEdit(contact)}>
              Edit
            </button>
            <button type="button" className="danger-outline" onClick={() => onDelete(contact)}>
              Delete
            </button>
          </>
        )}
        <button type="button" onClick={onClose}>
          Close
        </button>
      </div>
    </div>
  )
}
