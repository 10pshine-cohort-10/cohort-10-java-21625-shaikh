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
  emails: [{ id: 1, address: 'ali@example.com', label: 'WORK' }],
  phones: [{ id: 1, number: '+923001234567', label: 'WORK' }],
}
const ZARA = {
  id: 5,
  firstName: 'Zara',
  lastName: 'Ali',
  title: 'Designer',
  emails: [{ id: 9, address: 'zara@example.com', label: 'WORK' }],
  phones: [{ id: 9, number: '+923331234567', label: 'HOME' }],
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

// Opens the page, waits for the list, and opens the Create pop-up.
async function openCreateForm() {
  const { user } = renderApp('/contacts')
  await screen.findByText('Ali Khan')
  await user.click(screen.getByRole('button', { name: 'New contact' }))
  expect(screen.getByRole('dialog', { name: 'New contact' })).toBeInTheDocument()
  return user
}

async function fillNames(user, first, last) {
  await user.type(screen.getByLabelText('First name'), first)
  await user.type(screen.getByLabelText('Last name'), last)
}

describe('create contact', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    alreadyLoggedIn()
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI]))
  })

  it('asks for a first and last name and does not call the backend when they are empty', async () => {
    const user = await openCreateForm()

    await user.click(screen.getByRole('button', { name: 'Create contact' }))

    expect(screen.getByText('Enter a first name.')).toBeInTheDocument()
    expect(screen.getByText('Enter a last name.')).toBeInTheDocument()
    expect(contactsApi.createContact).not.toHaveBeenCalled()
    expect(screen.getByRole('dialog', { name: 'New contact' })).toBeInTheDocument()
  })

  it('rejects an email and a phone number that are not valid', async () => {
    const user = await openCreateForm()
    await fillNames(user, 'Zara', 'Ali')

    await user.type(screen.getByLabelText('Email 1'), 'not-an-email')
    await user.type(screen.getByLabelText('Phone 1'), '12ab')
    await user.click(screen.getByRole('button', { name: 'Create contact' }))

    expect(screen.getByText('Enter a valid email address.')).toBeInTheDocument()
    expect(
      screen.getByText('Use 7 to 15 digits, with an optional + at the start.'),
    ).toBeInTheDocument()
    expect(contactsApi.createContact).not.toHaveBeenCalled()
  })

  it('creates the contact, closes the form, shows a notice and reloads the list', async () => {
    contactsApi.createContact.mockResolvedValue({ id: 5 })
    const user = await openCreateForm()

    await fillNames(user, '  Zara', 'Ali  ')
    await user.type(screen.getByLabelText('Title (optional)'), 'Designer')
    await user.type(screen.getByLabelText('Email 1'), 'zara@example.com')
    await user.type(screen.getByLabelText('Phone 1'), '+923331234567')
    await user.selectOptions(screen.getByLabelText('Phone 1 label'), 'HOME')
    contactsApi.listContacts.mockResolvedValue(pageOf([ALI, ZARA]))
    await user.click(screen.getByRole('button', { name: 'Create contact' }))

    expect(await screen.findByText('Zara Ali')).toBeInTheDocument()
    expect(contactsApi.createContact).toHaveBeenCalledWith({
      firstName: 'Zara',
      lastName: 'Ali',
      title: 'Designer',
      emails: [{ address: 'zara@example.com', label: 'WORK' }],
      phones: [{ number: '+923331234567', label: 'HOME' }],
    })
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(screen.getByText('Contact created.')).toBeInTheDocument()
    expect(contactsApi.listContacts).toHaveBeenLastCalledWith({ page: 0, size: 10, search: '' })
  })

  it('keeps the form open and shows the backend message when saving fails', async () => {
    contactsApi.createContact.mockRejectedValue(
      apiError(409, { message: 'Contact limit reached: you can have at most 1000 contacts' }),
    )
    const user = await openCreateForm()
    await fillNames(user, 'Zara', 'Ali')

    await user.click(screen.getByRole('button', { name: 'Create contact' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Contact limit reached: you can have at most 1000 contacts',
    )
    expect(screen.getByRole('dialog', { name: 'New contact' })).toBeInTheDocument()
    expect(screen.getByLabelText('First name')).toHaveValue('Zara')
    expect(screen.getByRole('button', { name: 'Create contact' })).toBeEnabled()
  })

  it('closes with Cancel or with Escape and saves nothing', async () => {
    const user = await openCreateForm()

    await user.click(screen.getByRole('button', { name: 'Cancel' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'New contact' }))
    expect(screen.getByRole('dialog', { name: 'New contact' })).toBeInTheDocument()
    await user.keyboard('{Escape}')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

    expect(contactsApi.createContact).not.toHaveBeenCalled()
  })

  it('adds and removes email rows', async () => {
    const user = await openCreateForm()
    expect(screen.queryByLabelText('Email 2')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Add email' }))
    expect(screen.getByLabelText('Email 2')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Remove email 2' }))
    expect(screen.queryByLabelText('Email 2')).not.toBeInTheDocument()
    expect(screen.getByLabelText('Email 1')).toBeInTheDocument()
  })
})