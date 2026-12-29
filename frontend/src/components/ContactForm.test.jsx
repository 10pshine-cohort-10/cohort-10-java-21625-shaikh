import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { apiError } from '../test/renderApp.jsx'
import ContactForm from './ContactForm.jsx'

function renderForm(onSubmit = vi.fn()) {
  const user = userEvent.setup()
  render(<ContactForm submitLabel="Save" onSubmit={onSubmit} onCancel={vi.fn()} />)
  return { user }
}

describe('contact form errors and screen readers', () => {
  it('links the name errors to their boxes', async () => {
    const { user } = renderForm()

    await user.click(screen.getByRole('button', { name: 'Save' }))

    const firstName = screen.getByLabelText('First name')
    expect(firstName).toHaveAttribute('aria-invalid', 'true')
    expect(firstName).toHaveAccessibleDescription('Enter a first name.')
    const lastName = screen.getByLabelText('Last name')
    expect(lastName).toHaveAttribute('aria-invalid', 'true')
    expect(lastName).toHaveAccessibleDescription('Enter a last name.')
  })

  it('links the email and phone errors to their rows', async () => {
    const { user } = renderForm()
    await user.type(screen.getByLabelText('First name'), 'Zara')
    await user.type(screen.getByLabelText('Last name'), 'Ali')
    await user.type(screen.getByLabelText('Email 1'), 'not-an-email')
    await user.type(screen.getByLabelText('Phone 1'), '12ab')

    await user.click(screen.getByRole('button', { name: 'Save' }))

    const email = screen.getByLabelText('Email 1')
    expect(email).toHaveAttribute('aria-invalid', 'true')
    expect(email).toHaveAccessibleDescription('Enter a valid email address.')
    const phone = screen.getByLabelText('Phone 1')
    expect(phone).toHaveAttribute('aria-invalid', 'true')
    expect(phone).toHaveAccessibleDescription(
      'Use 7 to 15 digits, with an optional + at the start.',
    )
  })

  it('does not mark a box that has no error', async () => {
    const { user } = renderForm()
    await user.type(screen.getByLabelText('First name'), 'Zara')

    await user.click(screen.getByRole('button', { name: 'Save' }))

    expect(screen.getByLabelText('First name')).not.toHaveAttribute('aria-invalid')
    expect(screen.getByLabelText('First name')).not.toHaveAttribute('aria-describedby')
    expect(screen.getByLabelText('Last name')).toHaveAttribute('aria-invalid', 'true')
  })

  it('links an error that comes from the backend to its box too', async () => {
    const onSubmit = vi.fn().mockRejectedValue(
      apiError(400, {
        message: 'Validation failed',
        validationErrors: { firstName: 'must not be blank' },
      }),
    )
    const { user } = renderForm(onSubmit)
    await user.type(screen.getByLabelText('First name'), 'Zara')
    await user.type(screen.getByLabelText('Last name'), 'Ali')

    await user.click(screen.getByRole('button', { name: 'Save' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Validation failed')
    const firstName = screen.getByLabelText('First name')
    expect(firstName).toHaveAttribute('aria-invalid', 'true')
    expect(firstName).toHaveAccessibleDescription('must not be blank')
  })
})