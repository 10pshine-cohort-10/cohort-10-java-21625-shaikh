import { act, screen, waitFor } from '@testing-library/react'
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
const SARA = {
  id: 2,
  firstName: 'Sara',
  lastName: 'Ahmed',
  title: null,
  emails: [],
  phones: [],
}

function pageOf(content, extra = {}) {
  return {
    content,
    page: 0,
    size: 10,
    totalElements: content.length,
    totalPages: content.length === 0 ? 0 : 1,
    ...extra,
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

describe('reloading when the list has changed', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    alreadyLoggedIn()
  })

  it('steps back to the last page that exists when the page it asked for is gone', async () => {
    contactsApi.listContacts.mockResolvedValueOnce(
      pageOf([SARA], { totalElements: 12, totalPages: 2 }),
    )
    // After that, only one page exists: a page past the end comes back empty, like the real backend.
    contactsApi.listContacts.mockImplementation(async ({ page }) =>
      page === 0
        ? pageOf([SARA], { totalElements: 10, totalPages: 1 })
        : pageOf([], { page, totalElements: 10, totalPages: 1 }),
    )
    const { user } = renderApp('/contacts')
    await screen.findByText('Page 1 of 2 (12 contacts)')

    await user.click(screen.getByRole('button', { name: 'Next' }))

    expect(await screen.findByText('Page 1 of 1 (10 contacts)')).toBeInTheDocument()
    expect(screen.getByText('Sara Ahmed')).toBeInTheDocument()
    expect(screen.queryByText('You have no contacts yet.')).not.toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 0, size: 10, search: '' })
  })

  it('keeps the search when it steps back', async () => {
    contactsApi.listContacts.mockImplementation(async ({ page, search }) => {
      if (search === 'ali') {
        return page === 0
          ? pageOf([ALI], { totalElements: 11, totalPages: 2 })
          : pageOf([], { page, totalElements: 1, totalPages: 1 })
      }
      return pageOf([SARA])
    })
    const { user } = renderApp('/contacts')
    await screen.findByText('Sara Ahmed')

    await user.type(screen.getByLabelText('Search by name'), 'ali')
    await user.click(screen.getByRole('button', { name: 'Search' }))
    await screen.findByText('Page 1 of 2 (11 contacts)')
    await user.click(screen.getByRole('button', { name: 'Next' }))

    await waitFor(() =>
      expect(contactsApi.listContacts).toHaveBeenLastCalledWith({
        page: 0,
        size: 10,
        search: 'ali',
      }),
    )
    expect(contactsApi.listContacts).toHaveBeenCalledTimes(4)
  })

  it('keeps the page of the newer search when an earlier delete finishes', async () => {
    const removal = deferred()
    contactsApi.deleteContact.mockReturnValue(removal.promise)
    contactsApi.listContacts.mockImplementation(async ({ page, search }) => {
      if (search === 'zzz') {
        return pageOf([SARA], { page, totalElements: 12, totalPages: 2 })
      }
      return page === 0
        ? pageOf([SARA], { totalElements: 11, totalPages: 2 })
        : pageOf([ALI], { page: 1, totalElements: 11, totalPages: 2 })
    })
    const { user } = renderApp('/contacts')
    await screen.findByText('Page 1 of 2 (11 contacts)')
    await user.click(screen.getByRole('button', { name: 'Next' }))

    // Start deleting the only contact on page 2, then move on to another search while it runs.
    await user.click(await screen.findByRole('button', { name: 'Delete Ali Khan' }))
    await user.click(screen.getByRole('button', { name: 'Delete contact' }))
    await user.keyboard('{Escape}')
    await user.type(screen.getByLabelText('Search by name'), 'zzz')
    await user.click(screen.getByRole('button', { name: 'Search' }))
    await screen.findByText('Page 1 of 2 (12 contacts)')
    await user.click(screen.getByRole('button', { name: 'Next' }))
    await screen.findByText('Page 2 of 2 (12 contacts)')

    // The same arguments were already used above, so count: finishing the delete must make
    // exactly one more list call, for the page and search the user has now.
    const callsBefore = contactsApi.listContacts.mock.calls.length
    await act(async () => {
      removal.resolve(undefined)
    })

    expect(contactsApi.listContacts).toHaveBeenCalledTimes(callsBefore + 1)
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({
      page: 1,
      size: 10,
      search: 'zzz',
    })
  })
})