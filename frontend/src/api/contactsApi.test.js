import { beforeEach, describe, expect, it, vi } from 'vitest'
import client from './client.js'
import {
  createContact,
  deleteContact,
  getContact,
  listContacts,
  updateContact,
} from './contactsApi.js'

// The real client would call the network, so every method is replaced by a spy.
vi.mock('./client.js', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}))

const aPage = { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 }

describe('contactsApi', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('lists the first page of 10 by default and returns the page', async () => {
    client.get.mockResolvedValue({ data: aPage })

    const result = await listContacts()

    expect(client.get).toHaveBeenCalledWith('/contacts', { params: { page: 0, size: 10 } })
    expect(result).toBe(aPage)
  })

  it('sends a trimmed search text with the page and size', async () => {
    client.get.mockResolvedValue({ data: aPage })

    await listContacts({ page: 2, size: 5, search: '  ali  ' })

    expect(client.get).toHaveBeenCalledWith('/contacts', {
      params: { page: 2, size: 5, search: 'ali' },
    })
  })

  it('does not send a blank search', async () => {
    client.get.mockResolvedValue({ data: aPage })

    await listContacts({ search: '   ' })

    expect(client.get).toHaveBeenCalledWith('/contacts', { params: { page: 0, size: 10 } })
  })

  it('gets one contact by id', async () => {
    client.get.mockResolvedValue({ data: { id: 7 } })

    const result = await getContact(7)

    expect(client.get).toHaveBeenCalledWith('/contacts/7')
    expect(result).toEqual({ id: 7 })
  })

  it('creates a contact with trimmed names, no empty rows and no owner id', async () => {
    client.post.mockResolvedValue({ data: { id: 1 } })

    await createContact({
      firstName: '  Ali ',
      lastName: 'Khan  ',
      title: '   ',
      emails: [
        { address: ' ali@example.com ', label: 'WORK' },
        { address: '  ', label: 'OTHER' },
      ],
      phones: [{ number: '', label: 'HOME' }],
    })

    expect(client.post).toHaveBeenCalledWith('/contacts', {
      firstName: 'Ali',
      lastName: 'Khan',
      title: null,
      emails: [{ address: 'ali@example.com', label: 'WORK' }],
      phones: [],
    })
  })

  it('updates a contact with a PUT to its own id', async () => {
    client.put.mockResolvedValue({ data: { id: 3 } })

    await updateContact(3, {
      firstName: 'Sara',
      lastName: 'Ahmed',
      title: 'Manager',
      emails: [],
      phones: [{ number: '+923001234567', label: 'WORK' }],
    })

    expect(client.put).toHaveBeenCalledWith('/contacts/3', {
      firstName: 'Sara',
      lastName: 'Ahmed',
      title: 'Manager',
      emails: [],
      phones: [{ number: '+923001234567', label: 'WORK' }],
    })
  })

  it('deletes a contact by id', async () => {
    client.delete.mockResolvedValue({ status: 204 })

    await deleteContact(9)

    expect(client.delete).toHaveBeenCalledWith('/contacts/9')
  })
})
