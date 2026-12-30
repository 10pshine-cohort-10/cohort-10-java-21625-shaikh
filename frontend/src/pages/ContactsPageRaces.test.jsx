import { act, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as contactsApi from '../api/contactsApi.js'
import { alreadyLoggedIn, renderApp } from '../test/renderApp.jsx'

// The backend is replaced by a fake, so these tests need no server.
vi.mock('../api/contactsApi.js')

const ALI = {
  id: 1,
  firstName: 'Ali',
  lastName: 'Khan',
  title: null,
  emails: [],
  phones: [],
}

function pageOf(content) {
  return {
    content,
    page: 0,
    size: 10,
    totalElements: content.length,
    totalPages: content.length === 0 ? 0 : 1,
  }
}

// A promise the test answers by hand, to decide when "the backend" replies.
function deferred() {
  let resolve
  const promise = new Promise((done) => {
    resolve = done
  })
  return { promise, resolve }
}

describe('answers that arrive at a bad moment', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    alreadyLoggedIn()
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI]))
  })

  it('does not let the user delete a row while a new search is loading', async () => {
    const { user } = renderApp('/contacts')
    await screen.findByText('Ali Khan')

    contactsApi.listContacts.mockReturnValue(new Promise(() => {})) // a search that never answers
    await user.type(screen.getByLabelText('Search by name'), 'zzz')
    await user.click(screen.getByRole('button', { name: 'Search' }))

    expect(screen.getByRole('button', { name: 'Delete Ali Khan' })).toBeDisabled()
  })

  it('does not close a newer pop-up when an earlier save finishes', async () => {
    const create = deferred()
    contactsApi.createContact.mockReturnValue(create.promise)
    const { user } = renderApp('/contacts')
    await screen.findByText('Ali Khan')

    await user.click(screen.getByRole('button', { name: 'New contact' }))
    await user.type(screen.getByLabelText('First name'), 'Zara')
    await user.type(screen.getByLabelText('Last name'), 'Ali')
    await user.click(screen.getByRole('button', { name: 'Create contact' }))
    await user.keyboard('{Escape}') // closes the pop-up while the save is still running
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'New contact' }))
    await user.type(screen.getByLabelText('First name'), 'Draft')
    await act(async () => {
      create.resolve({ id: 5 })
    })

    expect(screen.getByRole('dialog', { name: 'New contact' })).toBeInTheDocument()
    expect(screen.getByLabelText('First name')).toHaveValue('Draft')
    expect(contactsApi.listContacts).toHaveBeenCalledTimes(2)
  })

  it('keeps the search typed meanwhile when an earlier update finishes', async () => {
    const update = deferred()
    contactsApi.updateContact.mockReturnValue(update.promise)
    const { user } = renderApp('/contacts')
    await screen.findByText('Ali Khan')

    await user.click(screen.getByRole('button', { name: 'Edit Ali Khan' }))
    await user.click(screen.getByRole('button', { name: 'Save changes' }))
    await user.keyboard('{Escape}')

    contactsApi.listContacts.mockResolvedValue(pageOf([]))
    await user.type(screen.getByLabelText('Search by name'), 'zzz')
    await user.click(screen.getByRole('button', { name: 'Search' }))
    await screen.findByText('No contacts match your search.')

    // The search above already used the same arguments, so count: finishing the update must
    // make exactly one more list call, for the search the user has now.
    const callsBefore = contactsApi.listContacts.mock.calls.length
    await act(async () => {
      update.resolve(ALI)
    })

    expect(contactsApi.listContacts).toHaveBeenCalledTimes(callsBefore + 1)
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({
      page: 0,
      size: 10,
      search: 'zzz',
    })
  })
})