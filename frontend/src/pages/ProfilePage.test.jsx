import { screen, waitFor, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as usersApi from '../api/usersApi.js'
import { alreadyLoggedIn, apiError, renderApp } from '../test/renderApp.jsx'

// The backend is replaced by a fake, so these tests need no server.
vi.mock('../api/usersApi.js')

const PROFILE = {
  id: 1,
  email: 'demo.user@example.com',
  phone: '+923001234567',
  createdAt: '2026-12-01T12:00:00Z',
}

beforeEach(() => {
  vi.resetAllMocks()
  sessionStorage.clear()
  alreadyLoggedIn()
})

// Opens the profile page and waits until the details are shown.
async function openProfile(profile = PROFILE) {
  usersApi.getProfile.mockResolvedValue(profile)
  const { user } = renderApp('/profile')
  await screen.findByText('Member since')
  return user
}

// Opens the page and then the Change password pop-up.
async function openChangePassword() {
  const user = await openProfile()
  await user.click(screen.getByRole('button', { name: 'Change password' }))
  const dialog = screen.getByRole('dialog', { name: 'Change password' })
  return { user, dialog }
}

async function fillPasswords(user, dialog, { current, next, confirm }) {
  await user.type(within(dialog).getByLabelText('Current password'), current)
  await user.type(within(dialog).getByLabelText('New password'), next)
  await user.type(within(dialog).getByLabelText('Confirm new password'), confirm)
}

describe('profile page', () => {
  it('says that the details are loading, then shows email, phone and the sign-up date', async () => {
    usersApi.getProfile.mockResolvedValue(PROFILE)
    renderApp('/profile')

    expect(screen.getByText('Loading your profile...')).toBeInTheDocument()

    expect(await screen.findByText('demo.user@example.com')).toBeInTheDocument()
    expect(screen.getByText('+923001234567')).toBeInTheDocument()
    expect(screen.getByText('December 1, 2026')).toBeInTheDocument()
    expect(usersApi.getProfile).toHaveBeenCalledTimes(1)
  })

  it('says "Not provided" for a phone number or an email the user never gave', async () => {
    await openProfile({ ...PROFILE, phone: null })
    expect(screen.getByText('demo.user@example.com')).toBeInTheDocument()
    expect(screen.getByText('Not provided')).toBeInTheDocument()
  })

  it('says "Not provided" for an email when the user registered with a phone only', async () => {
    await openProfile({ ...PROFILE, email: null })
    expect(screen.getByText('+923001234567')).toBeInTheDocument()
    expect(screen.getByText('Not provided')).toBeInTheDocument()
  })

  it('shows an error and loads the details again after Try again', async () => {
    usersApi.getProfile
      .mockRejectedValueOnce(apiError(500, { message: 'Something went wrong' }))
      .mockResolvedValueOnce(PROFILE)
    const { user } = renderApp('/profile')

    expect(await screen.findByRole('alert')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Change password' })).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByText('demo.user@example.com')).toBeInTheDocument()
    expect(usersApi.getProfile).toHaveBeenCalledTimes(2)
  })

  it('opens the change password form in a pop-up and closes it with Cancel', async () => {
    const { user, dialog } = await openChangePassword()

    expect(within(dialog).getByLabelText('Current password')).toBeInTheDocument()
    expect(within(dialog).getByRole('button', { name: 'Reset' })).toBeInTheDocument()

    await user.click(within(dialog).getByRole('button', { name: 'Cancel' }))

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(usersApi.changePassword).not.toHaveBeenCalled()
  })

  it('changes the password, closes the pop-up and shows a notice', async () => {
    usersApi.changePassword.mockResolvedValue(undefined)
    const { user, dialog } = await openChangePassword()
    await fillPasswords(user, dialog, {
      current: 'OldPass123',
      next: 'NewPass456',
      confirm: 'NewPass456',
    })

    await user.click(within(dialog).getByRole('button', { name: 'Change password' }))

    expect(usersApi.changePassword).toHaveBeenCalledWith({
      currentPassword: 'OldPass123',
      newPassword: 'NewPass456',
    })
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(screen.getByText('Password changed.')).toBeInTheDocument()
  })

  it('keeps the pop-up open and shows the message when the current password is wrong', async () => {
    usersApi.changePassword.mockRejectedValue(
      apiError(400, {
        message: 'Validation failed',
        validationErrors: { currentPassword: 'Current password is incorrect' },
      }),
    )
    const { user, dialog } = await openChangePassword()
    await fillPasswords(user, dialog, {
      current: 'WrongPass1',
      next: 'NewPass456',
      confirm: 'NewPass456',
    })

    await user.click(within(dialog).getByRole('button', { name: 'Change password' }))

    await waitFor(() =>
      expect(within(dialog).getByLabelText('Current password')).toHaveAccessibleDescription(
        'Current password is incorrect',
      ),
    )
    expect(screen.getByRole('dialog')).toBeInTheDocument()
    expect(screen.queryByText('Password changed.')).not.toBeInTheDocument()
  })

  it('logs out from the profile page and forgets the saved login', async () => {
    const user = await openProfile()
    expect(sessionStorage.getItem('cms.token')).not.toBeNull()

    await user.click(screen.getByRole('button', { name: 'Log out' }))

    expect(sessionStorage.getItem('cms.token')).toBeNull()
    expect(screen.queryByRole('heading', { name: 'My profile' })).not.toBeInTheDocument()
  })
})