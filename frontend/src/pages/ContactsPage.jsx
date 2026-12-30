import { useEffect, useRef, useState } from 'react'
import { createContact, deleteContact, listContacts, updateContact } from '../api/contactsApi.js'
import { toApiError } from '../api/errors.js'
import ContactDetails from '../components/ContactDetails.jsx'
import ContactForm from '../components/ContactForm.jsx'
import { toFormValues } from '../components/contactFormValues.js'
import DeleteContactConfirm from '../components/DeleteContactConfirm.jsx'
import Modal from '../components/Modal.jsx'
import './ContactsPage.css'

const PAGE_SIZE = 10
// No name can be longer than this (100 + a space + 100), so a longer search could never match.
const MAX_SEARCH_LENGTH = 201

export default function ContactsPage() {
  const [searchText, setSearchText] = useState('')
  // What is being asked of the backend. "attempt" changes when the same request is repeated.
  const [request, setRequest] = useState({ page: 0, search: '', attempt: 0 })
  const [state, setState] = useState({ status: 'loading', data: null, message: '' })
  // Which pop-up is open: null (none), { mode: 'create' }, { mode: 'details', contactId },
  // or { mode: 'edit' | 'delete', contact }.
  const [modal, setModal] = useState(null)
  const [notice, setNotice] = useState('')
  // Counts the pop-ups: it goes up every time one opens or closes. A save that finishes later
  // compares the number it started with, so it only closes the pop-up if it is still the same one.
  const dialogCounter = useRef(0)

  const { status, data, message } = state
  const contacts = data?.content ?? []
  const totalPages = Math.max(data?.totalPages ?? 1, 1)
  const currentPage = data?.page ?? 0
  const loading = status === 'loading'

  useEffect(() => {
    // If the request changes before an answer arrives, the old answer must be ignored,
    // otherwise a slow old answer could replace the newer one on the screen.
    let ignore = false
    listContacts({ page: request.page, size: PAGE_SIZE, search: request.search })
      .then((answer) => {
        if (ignore) {
          return
        }
        // A page past the end comes back empty. That happens when contacts were deleted here or
        // somewhere else. Ask again for the last page that exists, with the same search. The list
        // stays in its "loading" state meanwhile, so "no contacts" is never shown by mistake.
        if (answer.content.length === 0 && answer.page > 0 && answer.page >= answer.totalPages) {
          // Only correct the request that produced this answer. If a newer request has been
          // queued but not shown yet (for example a save that resets the list), leave it alone.
          setRequest((previous) =>
            previous.attempt !== request.attempt
              ? previous
              : {
                  ...previous,
                  page: Math.max(answer.totalPages - 1, 0),
                  attempt: previous.attempt + 1,
                },
          )
          return
        }
        setState({ status: 'ready', data: answer, message: '' })
      })
      .catch((error) => {
        if (!ignore) {
          setState({ status: 'error', data: null, message: toApiError(error).message })
        }
      })
    return () => {
      ignore = true
    }
  }, [request])

  // "change" is a new request ({ page, search }) or a function that receives the latest request
  // and returns the one to make. Using the latest request means a slow earlier action cannot
  // bring back an old page or search.
  function ask(change) {
    setNotice('')
    setState((previous) => ({ ...previous, status: 'loading' }))
    setRequest((previous) => {
      const next = typeof change === 'function' ? change(previous) : change
      return { page: next.page, search: next.search, attempt: previous.attempt + 1 }
    })
  }

  function handleSearch(event) {
    event.preventDefault()
    ask({ page: 0, search: searchText.trim() })
  }

  function openModal(next) {
    setNotice('')
    dialogCounter.current += 1
    setModal(next)
  }

  function closeModal() {
    dialogCounter.current += 1
    setModal(null)
  }

  // A failure is thrown on purpose: the form (or the question) catches it and shows the message.
  async function handleCreate(values) {
    const dialog = dialogCounter.current
    await createContact(values)
    if (dialogCounter.current === dialog) {
      closeModal()
      setSearchText('')
      ask({ page: 0, search: '' })
    } else {
      // The user moved on while saving: leave their screen alone and only refresh the list.
      ask((previous) => previous)
    }
    setNotice('Contact created.')
  }

  async function handleUpdate(contactId, values) {
    const dialog = dialogCounter.current
    await updateContact(contactId, values)
    if (dialogCounter.current === dialog) {
      closeModal()
    }
    // The page and search the user has now, not the ones from when Save was pressed.
    ask((previous) => previous)
    setNotice('Contact updated.')
  }

  async function handleDelete(contact) {
    const dialog = dialogCounter.current
    await deleteContact(contact.id)
    if (dialogCounter.current === dialog) {
      closeModal()
    }
    // Ask again for the page and search the user has now. If that page no longer exists (the
    // deleted contact was the only one on the last page), the list steps back by itself.
    ask((previous) => previous)
    setNotice('Contact deleted.')
  }

  return (
    <main className="contacts-page" aria-busy={loading}>
      <div className="contacts-header">
        <h1>Contacts</h1>
        <button type="button" onClick={() => openModal({ mode: 'create' })}>
          New contact
        </button>
      </div>

      {notice && (
        <p role="status" className="contacts-notice">
          {notice}
        </p>
      )}

      <form className="contacts-search" role="search" onSubmit={handleSearch}>
        <label htmlFor="contact-search">Search by name</label>
        <input
          id="contact-search"
          type="search"
          value={searchText}
          maxLength={MAX_SEARCH_LENGTH}
          onChange={(event) => setSearchText(event.target.value)}
        />
        <button type="submit">Search</button>
      </form>

      {status === 'error' && (
        <div className="contacts-error">
          <p role="alert">{message}</p>
          <button type="button" onClick={() => ask((previous) => previous)}>
            Try again
          </button>
        </div>
      )}

      {loading && data === null && <p role="status">Loading contacts...</p>}

      {status === 'ready' && contacts.length === 0 && (
        <p>{request.search ? 'No contacts match your search.' : 'You have no contacts yet.'}</p>
      )}

      {contacts.length > 0 && (
        <div className="contacts-table-wrap">
          <table className="contacts-table" aria-label="Contacts">
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Title</th>
                <th scope="col">Email</th>
                <th scope="col">Phone</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {contacts.map((contact) => {
                const fullName = `${contact.firstName} ${contact.lastName}`
                return (
                  <tr key={contact.id}>
                    <td>
                      <button
                        type="button"
                        className="link-button"
                        aria-label={`View ${fullName}`}
                        onClick={() => openModal({ mode: 'details', contactId: contact.id })}
                      >
                        {fullName}
                      </button>
                    </td>
                    <td>{contact.title ?? ''}</td>
                    <td>{contact.emails[0]?.address ?? ''}</td>
                    <td>{contact.phones[0]?.number ?? ''}</td>
                    <td>
                      <div className="contacts-actions">
                        <button
                          type="button"
                          className="secondary-button"
                          aria-label={`Edit ${fullName}`}
                          onClick={() => openModal({ mode: 'edit', contact })}
                        >
                          Edit
                        </button>
                        {/* While a new page or search is loading, these rows are the old ones. */}
                        <button
                          type="button"
                          className="danger-outline"
                          aria-label={`Delete ${fullName}`}
                          disabled={loading}
                          onClick={() => openModal({ mode: 'delete', contact })}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}

      {data !== null && (
        <nav className="contacts-paging" aria-label="Pages">
          <button
            type="button"
            disabled={loading || currentPage === 0}
            onClick={() => ask({ page: currentPage - 1, search: request.search })}
          >
            Previous
          </button>
          <span>{`Page ${currentPage + 1} of ${totalPages} (${data.totalElements} contacts)`}</span>
          <button
            type="button"
            disabled={loading || currentPage + 1 >= totalPages}
            onClick={() => ask({ page: currentPage + 1, search: request.search })}
          >
            Next
          </button>
        </nav>
      )}

      {modal?.mode === 'create' && (
        <Modal title="New contact" onClose={closeModal}>
          <ContactForm
            submitLabel="Create contact"
            onSubmit={handleCreate}
            onCancel={closeModal}
          />
        </Modal>
      )}

      {modal?.mode === 'details' && (
        <Modal title="Contact details" onClose={closeModal}>
          <ContactDetails
            key={modal.contactId}
            contactId={modal.contactId}
            onEdit={(contact) => openModal({ mode: 'edit', contact })}
            onDelete={(contact) => openModal({ mode: 'delete', contact })}
            onClose={closeModal}
          />
        </Modal>
      )}

      {modal?.mode === 'edit' && (
        <Modal title="Edit contact" onClose={closeModal}>
          <ContactForm
            key={modal.contact.id}
            initialValues={toFormValues(modal.contact)}
            submitLabel="Save changes"
            onSubmit={(values) => handleUpdate(modal.contact.id, values)}
            onCancel={closeModal}
          />
        </Modal>
      )}

      {modal?.mode === 'delete' && (
        <Modal title="Delete contact" onClose={closeModal}>
          <DeleteContactConfirm
            contactName={`${modal.contact.firstName} ${modal.contact.lastName}`}
            onConfirm={() => handleDelete(modal.contact)}
            onCancel={closeModal}
          />
        </Modal>
      )}
    </main>
  )
}