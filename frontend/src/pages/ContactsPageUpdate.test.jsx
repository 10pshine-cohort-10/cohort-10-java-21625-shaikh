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
  emails: [{ id: 11, address: 'ali@example.com', label: 'WORK' }],
  phones: [{ id: 21, number: '+923001234567', label: 'WORK' }],
}
const SARA = {
  id: 2,
  firstName: 'Sara',
  lastName: 'Ahmed',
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

// Opens the page, waits for the list, and opens the Edit pop-up of one contact.
async function openEditForm(name = 'Ali Khan') {
  const { user } = renderApp('/contacts')
  await screen.findByText(name)
  await user.click(screen.getByRole('button', { name: `Edit ${name}` }))
  expect(screen.getByRole('dialog', { name: 'Edit contact' })).toBeInTheDocument()
  return user
}

describe('update contact', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    alreadyLoggedIn()
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI, SARA]))
  })

  it('opens the form filled with the current values of that contact', async () => {
    await openEditForm()

    expect(screen.getByLabelText('First name')).toHaveValue('Ali')
    expect(screen.getByLabelText('Last name')).toHaveValue('Khan')
    expect(screen.getByLabelText('Title (optional)')).toHaveValue('Engineer')
    expect(screen.getByLabelText('Email 1')).toHaveValue('ali@example.com')
    expect(screen.getByLabelText('Email 1 label')).toHaveValue('WORK')
    expect(screen.getByLabelText('Phone 1')).toHaveValue('+923001234567')
  })

  it('saves the changes, closes the form, shows a notice and reloads the list', async () => {
    contactsApi.updateContact.mockResolvedValue({ ...ALI, lastName: 'Noor' })
    const user = await openEditForm()

    await user.clear(screen.getByLabelText('Last name'))
    await user.type(screen.getByLabelText('Last name'), 'Noor')
    contactsApi.listContacts.mockResolvedValue(pageOf([{ ...ALI, lastName: 'Noor' }, SARA]))
    await user.click(screen.getByRole('button', { name: 'Save changes' }))

    expect(await screen.findByText('Ali Noor')).toBeInTheDocument()
    expect(contactsApi.updateContact).toHaveBeenCalledWith(1, {
      firstName: 'Ali',
      lastName: 'Noor',
      title: 'Engineer',
      emails: [{ address: 'ali@example.com', label: 'WORK' }],
      phones: [{ number: '+923001234567', label: 'WORK' }],
    })
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(screen.getByText('Contact updated.')).toBeInTheDocument()
  })

  it('stays on the same search after saving', async () => {
    contactsApi.updateContact.mockResolvedValue(ALI)
    const { user } = renderApp('/contacts')
    await screen.findByText('Ali Khan')
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI]))
    await user.type(screen.getByLabelText('Search by name'), 'ali')
    await user.click(screen.getByRole('button', { name: 'Search' }))
    await screen.findByText('Ali Khan')

    await user.click(screen.getByRole('button', { name: 'Edit Ali Khan' }))
    await user.click(screen.getByRole('button', { name: 'Save changes' }))

    expect(await screen.findByText('Contact updated.')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({
      page: 0,
      size: 10,
      search: 'ali',
    })
  })

  it('asks for a first name and does not call the backend when it is cleared', async () => {
    const user = await openEditForm()

    await user.clear(screen.getByLabelText('First name'))
    await user.click(screen.getByRole('button', { name: 'Save changes' }))

    expect(screen.getByText('Enter a first name.')).toBeInTheDocument()
    expect(contactsApi.updateContact).not.toHaveBeenCalled()
    expect(screen.getByRole('dialog', { name: 'Edit contact' })).toBeInTheDocument()
  })

  it('keeps the form open and shows the backend message when saving fails', async () => {
    contactsApi.updateContact.mockRejectedValue(apiError(404, { message: 'Contact not found' }))
    const user = await openEditForm()

    await user.click(screen.getByRole('button', { name: 'Save changes' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Contact not found')
    expect(screen.getByRole('dialog', { name: 'Edit contact' })).toBeInTheDocument()
    expect(screen.getByLabelText('First name')).toHaveValue('Ali')
  })

  it('shows no email rows for a contact without emails, and lets the user add one', async () => {
    const user = await openEditForm('Sara Ahmed')
    expect(screen.queryByLabelText('Email 1')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Add email' }))

    expect(screen.getByLabelText('Email 1')).toBeInTheDocument()
  })
})
