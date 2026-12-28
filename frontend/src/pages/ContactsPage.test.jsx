import { act, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as contactsApi from '../api/contactsApi.js'
import { alreadyLoggedIn, apiError, renderApp } from '../test/renderApp.jsx'

// The backend is replaced by a fake, so these tests need no server.
vi.mock('../api/contactsApi.js')

const ALI = {
  id: 1,
  firstName: 'Ali',
  lastName: 'Khan',
  title: 'Engineer',
  emails: [{ id: 1, address: 'ali@example.com', label: 'WORK' }],
  phones: [{ id: 1, number: '+923001234567', label: 'WORK' }],
}
const SARA = {
  id: 2,
  firstName: 'Sara',
  lastName: 'Ahmed',
  title: null,
  emails: [],
  phones: [],
}

// The shape of what the backend answers for a list.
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

describe('contacts list', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    alreadyLoggedIn()
  })

  it('shows my contacts with name, title, first email and first phone', async () => {
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI, SARA]))

    renderApp('/contacts')

    expect(await screen.findByText('Ali Khan')).toBeInTheDocument()
    expect(screen.getByText('Engineer')).toBeInTheDocument()
    expect(screen.getByText('ali@example.com')).toBeInTheDocument()
    expect(screen.getByText('+923001234567')).toBeInTheDocument()
    expect(screen.getByText('Sara Ahmed')).toBeInTheDocument()
    expect(screen.getByText('Page 1 of 1 (2 contacts)')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenCalledWith({ page: 0, size: 10, search: '' })
  })

  it('says so when there are no contacts yet', async () => {
    contactsApi.listContacts.mockResolvedValue(pageOf([]))

    renderApp('/contacts')

    expect(await screen.findByText('You have no contacts yet.')).toBeInTheDocument()
  })

  it('searches by name, starts again from the first page and says when nothing matches', async () => {
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI, SARA]))
    const { user } = renderApp('/contacts')
    await screen.findByText('Ali Khan')

    contactsApi.listContacts.mockResolvedValue(pageOf([]))
    await user.type(screen.getByLabelText('Search by name'), '  zzz ')
    await user.click(screen.getByRole('button', { name: 'Search' }))

    expect(await screen.findByText('No contacts match your search.')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 0, size: 10, search: 'zzz' })
  })

  it('moves between pages with Previous and Next', async () => {
    contactsApi.listContacts.mockResolvedValue(
      pageOf([ALI], { totalElements: 12, totalPages: 2 }),
    )
    const { user } = renderApp('/contacts')
    await screen.findByText('Page 1 of 2 (12 contacts)')
    expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled()

    contactsApi.listContacts.mockResolvedValue(
      pageOf([SARA], { page: 1, totalElements: 12, totalPages: 2 }),
    )
    await user.click(screen.getByRole('button', { name: 'Next' }))

    expect(await screen.findByText('Sara Ahmed')).toBeInTheDocument()
    expect(screen.getByText('Page 2 of 2 (12 contacts)')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 1, size: 10, search: '' })
    expect(screen.getByRole('button', { name: 'Next' })).toBeDisabled()

    contactsApi.listContacts.mockResolvedValue(
      pageOf([ALI], { totalElements: 12, totalPages: 2 }),
    )
    await user.click(screen.getByRole('button', { name: 'Previous' }))

    expect(await screen.findByText('Ali Khan')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 0, size: 10, search: '' })
  })

  it('shows the backend message and lets the user try again', async () => {
    contactsApi.listContacts.mockRejectedValueOnce(apiError(500, { message: 'Something broke' }))
    contactsApi.listContacts.mockResolvedValueOnce(pageOf([ALI]))
    const { user } = renderApp('/contacts')

    expect(await screen.findByRole('alert')).toHaveTextContent('Something broke')

    await user.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByText('Ali Khan')).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument())
  })

  it('ignores a slow old answer that arrives after a newer one', async () => {
    let answerFirstRequest
    contactsApi.listContacts.mockReturnValueOnce(
      new Promise((resolve) => {
        answerFirstRequest = resolve
      }),
    )
    contactsApi.listContacts.mockResolvedValueOnce(pageOf([ALI]))
    const { user } = renderApp('/contacts')

    await user.type(screen.getByLabelText('Search by name'), 'ali')
    await user.click(screen.getByRole('button', { name: 'Search' }))
    expect(await screen.findByText('Ali Khan')).toBeInTheDocument()

    await act(async () => {
      answerFirstRequest(pageOf([SARA]))
    })

    expect(screen.queryByText('Sara Ahmed')).not.toBeInTheDocument()
    expect(screen.getByText('Ali Khan')).toBeInTheDocument()
  })
})