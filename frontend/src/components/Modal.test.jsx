import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { describe, expect, it, vi } from 'vitest'
import Modal from './Modal.jsx'

// A pop-up with two controls, and a button "behind" it on the page.
function renderModal(onClose = vi.fn()) {
  const user = userEvent.setup()
  render(
    <>
      <button type="button">Behind</button>
      <Modal title="Question" onClose={onClose}>
        <input aria-label="First box" />
        <button type="button">Last button</button>
      </Modal>
    </>,
  )
  return { user, onClose }
}

// A button that opens a pop-up, to check where the focus goes when it closes.
function WithOpener() {
  const [open, setOpen] = useState(false)
  return (
    <>
      <button type="button" onClick={() => setOpen(true)}>
        Open
      </button>
      {open && (
        <Modal title="Question" onClose={() => setOpen(false)}>
          <button type="button">Inside</button>
        </Modal>
      )}
    </>
  )
}

describe('pop-up keyboard focus', () => {
  it('moves the focus into the pop-up when it opens', () => {
    renderModal()

    expect(screen.getByLabelText('First box')).toHaveFocus()
  })

  it('sends Tab from the last control back to the first', async () => {
    const { user } = renderModal()
    await user.click(screen.getByRole('button', { name: 'Last button' }))

    await user.tab()

    expect(screen.getByLabelText('First box')).toHaveFocus()
  })

  it('sends Shift+Tab from the first control to the last', async () => {
    const { user } = renderModal()
    expect(screen.getByLabelText('First box')).toHaveFocus()

    await user.tab({ shift: true })

    expect(screen.getByRole('button', { name: 'Last button' })).toHaveFocus()
  })

  it('never lets the focus reach a control behind the pop-up', async () => {
    const { user } = renderModal()

    for (let press = 0; press < 5; press += 1) {
      await user.tab()
      expect(screen.getByRole('button', { name: 'Behind' })).not.toHaveFocus()
    }
  })

  it('closes with Escape', async () => {
    const { user, onClose } = renderModal()

    await user.keyboard('{Escape}')

    expect(onClose).toHaveBeenCalledTimes(1)
  })

  it('gives the focus back to the button that opened it', async () => {
    const user = userEvent.setup()
    render(<WithOpener />)

    await user.click(screen.getByRole('button', { name: 'Open' }))
    expect(screen.getByRole('button', { name: 'Inside' })).toHaveFocus()

    await user.keyboard('{Escape}')

    expect(screen.getByRole('button', { name: 'Open' })).toHaveFocus()
  })
})