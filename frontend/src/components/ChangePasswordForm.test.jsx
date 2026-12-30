import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { apiError } from '../test/renderApp.jsx'
import ChangePasswordForm from './ChangePasswordForm.jsx'

function renderForm({ onSubmit = vi.fn(), onCancel = vi.fn() } = {}) {
  const user = userEvent.setup()
  render(<ChangePasswordForm onSubmit={onSubmit} onCancel={onCancel} />)
  return { user, onSubmit, onCancel }
}

async function fill(user, { current = '', next = '', confirm = '' }) {
  if (current) await user.type(screen.getByLabelText('Current password'), current)
  if (next) await user.type(screen.getByLabelText('New password'), next)
  if (confirm) await user.type(screen.getByLabelText('Confirm new password'), confirm)
}

const submitButton = () => screen.getByRole('button', { name: 'Change password' })

describe('change password form', () => {
  it('asks for the current and the new password and does not send an empty form', async () => {
    const { user, onSubmit } = renderForm()

    await user.click(submitButton())

    const current = screen.getByLabelText('Current password')
    expect(current).toHaveAttribute('aria-invalid', 'true')
    expect(current).toHaveAccessibleDescription('Enter your current password.')
    const next = screen.getByLabelText('New password')
    expect(next).toHaveAttribute('aria-invalid', 'true')
    expect(next).toHaveAccessibleDescription('Enter a new password.')
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('rejects a new password that is shorter than 8 characters', async () => {
    const { user, onSubmit } = renderForm()
    await fill(user, { current: 'OldPass123', next: 'Short1', confirm: 'Short1' })

    await user.click(submitButton())

    expect(screen.getByLabelText('New password')).toHaveAccessibleDescription(
      'Use 8 to 72 characters.',
    )
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('rejects a new password that is too long in bytes, even if it is short in characters', async () => {
    const { user, onSubmit } = renderForm()
    const tooManyBytes = 'é'.repeat(40) // 40 characters but 80 bytes
    await fill(user, { current: 'OldPass123', next: tooManyBytes, confirm: tooManyBytes })

    await user.click(submitButton())

    expect(screen.getByLabelText('New password')).toHaveAccessibleDescription(
      'Use at most 72 bytes (some characters count as more than one).',
    )
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('rejects a new password that is the same as the current one', async () => {
    const { user, onSubmit } = renderForm()
    await fill(user, { current: 'SamePass123', next: 'SamePass123', confirm: 'SamePass123' })

    await user.click(submitButton())

    expect(screen.getByLabelText('New password')).toHaveAccessibleDescription(
      'Choose a password that is different from the current one.',
    )
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('rejects a confirmation that does not match the new password', async () => {
    const { user, onSubmit } = renderForm()
    await fill(user, { current: 'OldPass123', next: 'NewPass456', confirm: 'NewPass457' })

    await user.click(submitButton())

    const confirm = screen.getByLabelText('Confirm new password')
    expect(confirm).toHaveAttribute('aria-invalid', 'true')
    expect(confirm).toHaveAccessibleDescription('The passwords do not match.')
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('sends only the current and the new password, never the confirmation', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    const { user } = renderForm({ onSubmit })
    await fill(user, { current: 'OldPass123', next: 'NewPass456', confirm: 'NewPass456' })

    await user.click(submitButton())

    expect(onSubmit).toHaveBeenCalledTimes(1)
    expect(onSubmit).toHaveBeenCalledWith({
      currentPassword: 'OldPass123',
      newPassword: 'NewPass456',
    })
  })

  it('shows a wrong current password under its box and keeps the form open', async () => {
    const onSubmit = vi.fn().mockRejectedValue(
      apiError(400, {
        message: 'Validation failed',
        validationErrors: { currentPassword: 'Current password is incorrect' },
      }),
    )
    const { user } = renderForm({ onSubmit })
    await fill(user, { current: 'WrongPass1', next: 'NewPass456', confirm: 'NewPass456' })

    await user.click(submitButton())

    const current = await screen.findByLabelText('Current password')
    await vi.waitFor(() =>
      expect(current).toHaveAccessibleDescription('Current password is incorrect'),
    )
    expect(current).toHaveAttribute('aria-invalid', 'true')
    expect(current).toHaveValue('WrongPass1')
    expect(submitButton()).toBeEnabled()
  })

  it('clears the boxes and the errors when Reset is pressed', async () => {
    const { user, onSubmit } = renderForm()
    await fill(user, { current: 'OldPass123', next: 'Short1', confirm: 'Other1' })
    await user.click(submitButton())
    expect(screen.getByLabelText('New password')).toHaveAttribute('aria-invalid', 'true')

    await user.click(screen.getByRole('button', { name: 'Reset' }))

    expect(screen.getByLabelText('Current password')).toHaveValue('')
    expect(screen.getByLabelText('New password')).toHaveValue('')
    expect(screen.getByLabelText('Confirm new password')).toHaveValue('')
    expect(screen.getByLabelText('New password')).not.toHaveAttribute('aria-invalid')
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('closes without sending anything when Cancel is pressed', async () => {
    const { user, onSubmit, onCancel } = renderForm()

    await user.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(onCancel).toHaveBeenCalledTimes(1)
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('disables all buttons while the password is being changed, so it cannot be sent twice', async () => {
    const onSubmit = vi.fn(() => new Promise(() => {})) // never finishes
    const { user } = renderForm({ onSubmit })
    await fill(user, { current: 'OldPass123', next: 'NewPass456', confirm: 'NewPass456' })

    await user.click(submitButton())

    expect(await screen.findByRole('button', { name: 'Saving...' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Cancel' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Reset' })).toBeDisabled()
    expect(onSubmit).toHaveBeenCalledTimes(1)
  })
})
