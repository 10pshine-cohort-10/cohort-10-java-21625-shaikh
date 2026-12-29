import { screen } from '@testing-library/react'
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

// Opens the page, waits for the list, and opens the delete question for one contact.
async function openDeleteQuestion(name = 'Ali Khan') {
  const { user } = renderApp('/contacts')
  await screen.findByText(name)
  await user.click(screen.getByRole('button', { name: `Delete ${name}` }))
  expect(screen.getByRole('dialog', { name: 'Delete contact' })).toBeInTheDocument()
  return user
}

describe('delete contact', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    alreadyLoggedIn()
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI, SARA]))
  })

  it('asks first, names the contact, and deletes nothing yet', async () => {
    await openDeleteQuestion()

    expect(screen.getByText(/Delete Ali Khan\?/)).toBeInTheDocument()
    expect(contactsApi.deleteContact).not.toHaveBeenCalled()
  })

  it('does nothing when the user cancels', async () => {
    const user = await openDeleteQuestion()

    await user.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(contactsApi.deleteContact).not.toHaveBeenCalled()
    expect(screen.getByText('Ali Khan')).toBeInTheDocument()
  })

  it('deletes the contact, closes the question, shows a notice and reloads the list', async () => {
    contactsApi.deleteContact.mockResolvedValue(undefined)
    const user = await openDeleteQuestion()

    contactsApi.listContacts.mockResolvedValue(pageOf([SARA]))
    await user.click(screen.getByRole('button', { name: 'Delete contact' }))

    expect(await screen.findByText('Contact deleted.')).toBeInTheDocument()
    expect(contactsApi.deleteContact).toHaveBeenCalledWith(1)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(screen.queryByText('Ali Khan')).not.toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 0, size: 10, search: '' })
  })

  it('keeps the question open and shows the backend message when deleting fails', async () => {
    contactsApi.deleteContact.mockRejectedValue(apiError(404, { message: 'Contact not found' }))
    const user = await openDeleteQuestion()

    await user.click(screen.getByRole('button', { name: 'Delete contact' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Contact not found')
    expect(screen.getByRole('dialog', { name: 'Delete contact' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Delete contact' })).toBeEnabled()
  })

  it('goes back one page when the only contact on the last page is deleted', async () => {
    contactsApi.listContacts.mockResolvedValueOnce(
      pageOf([SARA], { totalElements: 11, totalPages: 2 }),
    )
    const { user } = renderApp('/contacts')
    await screen.findByText('Page 1 of 2 (11 contacts)')

    contactsApi.listContacts.mockResolvedValueOnce(
      pageOf([ALI], { page: 1, totalElements: 11, totalPages: 2 }),
    )
    await user.click(screen.getByRole('button', { name: 'Next' }))
    await user.click(await screen.findByRole('button', { name: 'Delete Ali Khan' }))

    contactsApi.deleteContact.mockResolvedValue(undefined)
    // Like the real backend: page 2 is now past the end and comes back empty, and page 1 has the rest.
    contactsApi.listContacts.mockImplementation(async ({ page }) =>
      page === 0
        ? pageOf([SARA], { totalElements: 10, totalPages: 1 })
        : pageOf([], { page, totalElements: 10, totalPages: 1 }),
    )
    await user.click(screen.getByRole('button', { name: 'Delete contact' }))

    expect(await screen.findByText('Page 1 of 1 (10 contacts)')).toBeInTheDocument()
    expect(screen.getByText('Contact deleted.')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 0, size: 10, search: '' })
  })

  it('stays on the same page when other contacts remain on it', async () => {
    contactsApi.listContacts.mockResolvedValue(
      pageOf([SARA], { totalElements: 12, totalPages: 2 }),
    )
    const { user } = renderApp('/contacts')
    await screen.findByText('Page 1 of 2 (12 contacts)')

    contactsApi.listContacts.mockResolvedValue(
      pageOf([ALI, SARA], { page: 1, totalElements: 12, totalPages: 2 }),
    )
    await user.click(screen.getByRole('button', { name: 'Next' }))
    await user.click(await screen.findByRole('button', { name: 'Delete Ali Khan' }))

    contactsApi.deleteContact.mockResolvedValue(undefined)
    contactsApi.listContacts.mockResolvedValue(
      pageOf([SARA], { page: 1, totalElements: 11, totalPages: 2 }),
    )
    await user.click(screen.getByRole('button', { name: 'Delete contact' }))

    expect(await screen.findByText('Contact deleted.')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 1, size: 10, search: '' })
  })
})