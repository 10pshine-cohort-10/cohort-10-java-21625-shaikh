import { useEffect, useState } from 'react'
import { createContact, listContacts } from '../api/contactsApi.js'
import { toApiError } from '../api/errors.js'
import ContactForm from '../components/ContactForm.jsx'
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
  // Which pop-up is open: null (none) or 'create'.
  const [modal, setModal] = useState(null)
  const [notice, setNotice] = useState('')

  useEffect(() => {
    // If the request changes before an answer arrives, the old answer must be ignored,
    // otherwise a slow old answer could replace the newer one on the screen.
    let ignore = false
    listContacts({ page: request.page, size: PAGE_SIZE, search: request.search })
      .then((data) => {
        if (!ignore) {
          setState({ status: 'ready', data, message: '' })
        }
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

  function ask(nextRequest) {
    setNotice('')
    setState((previous) => ({ ...previous, status: 'loading' }))
    setRequest(nextRequest)
  }

  function handleSearch(event) {
    event.preventDefault()
    ask({ page: 0, search: searchText.trim(), attempt: request.attempt + 1 })
  }

  // A failure is thrown on purpose: the form catches it and shows the message.
  async function handleCreate(values) {
    await createContact(values)
    setModal(null)
    setSearchText('')
    ask({ page: 0, search: '', attempt: request.attempt + 1 })
    setNotice('Contact created.')
  }

  const { status, data, message } = state
  const contacts = data?.content ?? []
  const totalPages = Math.max(data?.totalPages ?? 1, 1)
  const currentPage = data?.page ?? 0
  const loading = status === 'loading'

  return (
    <main className="contacts-page" aria-busy={loading}>
      <div className="contacts-header">
        <h1>Contacts</h1>
        <button
          type="button"
          onClick={() => {
            setNotice('')
            setModal('create')
          }}
        >
          New contact
        </button>
      </div>

      {notice && <p role="status" className="contacts-notice">{notice}</p>}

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
          <button
            type="button"
            onClick={() => ask({ ...request, attempt: request.attempt + 1 })}
          >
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
              </tr>
            </thead>
            <tbody>
              {contacts.map((contact) => (
                <tr key={contact.id}>
                  <td>{`${contact.firstName} ${contact.lastName}`}</td>
                  <td>{contact.title ?? ''}</td>
                  <td>{contact.emails[0]?.address ?? ''}</td>
                  <td>{contact.phones[0]?.number ?? ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {data !== null && (
        <nav className="contacts-paging" aria-label="Pages">
          <button
            type="button"
            disabled={loading || currentPage === 0}
            onClick={() => ask({ ...request, page: currentPage - 1 })}
          >
            Previous
          </button>
          <span>{`Page ${currentPage + 1} of ${totalPages} (${data.totalElements} contacts)`}</span>
          <button
            type="button"
            disabled={loading || currentPage + 1 >= totalPages}
            onClick={() => ask({ ...request, page: currentPage + 1 })}
          >
            Next
          </button>
        </nav>
      )}

      {modal === 'create' && (
        <Modal title="New contact" onClose={() => setModal(null)}>
          <ContactForm
            submitLabel="Create contact"
            onSubmit={handleCreate}
            onCancel={() => setModal(null)}
          />
        </Modal>
      )}
    </main>
  )
}