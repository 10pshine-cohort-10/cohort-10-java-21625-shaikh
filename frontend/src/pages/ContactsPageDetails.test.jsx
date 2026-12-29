import { screen, within } from '@testing-library/react'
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
  emails: [
    { id: 11, address: 'ali@work.example.com', label: 'WORK' },
    { id: 12, address: 'ali@home.example.com', label: 'PERSONAL' },
  ],
  phones: [
    { id: 21, number: '+923001234567', label: 'WORK' },
    { id: 22, number: '+923011234567', label: 'HOME' },
  ],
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

// Opens the page, waits for the list, and opens the details of one contact.
async function openDetails(name = 'Ali Khan') {
  const { user } = renderApp('/contacts')
  await screen.findByText(name)
  await user.click(screen.getByRole('button', { name: `View ${name}` }))
  return user
}

describe('contact details', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    alreadyLoggedIn()
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI, SARA]))
    contactsApi.getContact.mockResolvedValue(ALI)
  })

  it('shows every email and phone of the contact with its label', async () => {
    await openDetails()

    const dialog = await screen.findByRole('dialog', { name: 'Contact details' })
    expect(await within(dialog).findByText('ali@home.example.com (Personal)')).toBeInTheDocument()
    expect(within(dialog).getByText('Ali Khan')).toBeInTheDocument()
    expect(within(dialog).getByText('Engineer')).toBeInTheDocument()
    expect(within(dialog).getByText('ali@work.example.com (Work)')).toBeInTheDocument()
    expect(within(dialog).getByText('+923001234567 (Work)')).toBeInTheDocument()
    expect(within(dialog).getByText('+923011234567 (Home)')).toBeInTheDocument()
    expect(contactsApi.getContact).toHaveBeenCalledWith(1)
  })

  it('says so when the contact has no emails or phones', async () => {
    contactsApi.getContact.mockResolvedValue(SARA)
    await openDetails('Sara Ahmed')

    expect(await screen.findByText('No emails.')).toBeInTheDocument()
    expect(screen.getByText('No phones.')).toBeInTheDocument()
  })

  it('shows the backend message when the contact cannot be loaded', async () => {
    contactsApi.getContact.mockRejectedValue(apiError(404, { message: 'Contact not found' }))
    await openDetails()

    expect(await screen.findByRole('alert')).toHaveTextContent('Contact not found')
    const dialog = screen.getByRole('dialog', { name: 'Contact details' })
    expect(within(dialog).queryByRole('button', { name: 'Edit' })).not.toBeInTheDocument()
    expect(within(dialog).getByRole('button', { name: 'Close' })).toBeInTheDocument()
  })

  it('opens the edit form with the loaded values', async () => {
    const user = await openDetails()
    const dialog = await screen.findByRole('dialog', { name: 'Contact details' })

    await user.click(await within(dialog).findByRole('button', { name: 'Edit' }))

    expect(screen.getByRole('dialog', { name: 'Edit contact' })).toBeInTheDocument()
    expect(screen.getByLabelText('First name')).toHaveValue('Ali')
    expect(screen.getByLabelText('Email 2')).toHaveValue('ali@home.example.com')
  })

  it('opens the delete question for that contact', async () => {
    const user = await openDetails()
    const dialog = await screen.findByRole('dialog', { name: 'Contact details' })

    await user.click(await within(dialog).findByRole('button', { name: 'Delete' }))

    expect(screen.getByRole('dialog', { name: 'Delete contact' })).toBeInTheDocument()
    expect(screen.getByText(/Delete Ali Khan\?/)).toBeInTheDocument()
    expect(contactsApi.deleteContact).not.toHaveBeenCalled()
  })

  it('closes with the Close button', async () => {
    const user = await openDetails()
    const dialog = await screen.findByRole('dialog', { name: 'Contact details' })

    await user.click(within(dialog).getByRole('button', { name: 'Close' }))

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })
})