import { beforeEach, describe, expect, it, vi } from 'vitest'
import client from './client.js'
import { changePassword, getProfile } from './usersApi.js'

// The real client would call the network, so every method is replaced by a spy.
vi.mock('./client.js', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}))

const aProfile = {
  id: 1,
  email: 'demo.user@example.com',
  phone: null,
  createdAt: '2026-12-01T10:00:00Z',
}

describe('usersApi', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('loads the logged-in user and returns the profile', async () => {
    client.get.mockResolvedValue({ data: aProfile })

    const result = await getProfile()

    expect(client.get).toHaveBeenCalledWith('/users/me')
    expect(result).toBe(aProfile)
  })

  it('sends both passwords exactly as typed, without trimming them', async () => {
    client.put.mockResolvedValue({ data: '' })

    await changePassword({ currentPassword: ' OldPass123 ', newPassword: ' NewPass456 ' })

    expect(client.put).toHaveBeenCalledWith('/users/me/password', {
      currentPassword: ' OldPass123 ',
      newPassword: ' NewPass456 ',
    })
  })

  it('returns nothing when the password was changed (the backend answers 204)', async () => {
    client.put.mockResolvedValue({ data: '' })

    const result = await changePassword({ currentPassword: 'OldPass123', newPassword: 'NewPass456' })

    expect(result).toBeUndefined()
  })

  it('lets a failed request reach the caller so the screen can show the error', async () => {
    const failure = new Error('Request failed with status code 400')
    client.put.mockRejectedValue(failure)

    await expect(
      changePassword({ currentPassword: 'wrong-one', newPassword: 'NewPass456' }),
    ).rejects.toBe(failure)
  })
})