import { useEffect, useId, useRef } from 'react'
import './Modal.css'

// Everything inside a pop-up that the keyboard can reach (disabled controls are skipped).
const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

// A pop-up box over the page. Escape closes it. The focus moves into it while it is open, Tab
// and Shift+Tab loop inside it instead of reaching the page behind, and the focus goes back to
// the button that opened it when it closes.
export default function Modal({ title, onClose, children }) {
  const titleId = useId()
  const dialogRef = useRef(null)
  const onCloseRef = useRef(onClose)

  // Keeps the latest onClose without re-running the effect below on every render.
  useEffect(() => {
    onCloseRef.current = onClose
  })

  useEffect(() => {
    const opener = document.activeElement
    const dialog = dialogRef.current
    const firstField = dialog?.querySelector(FOCUSABLE)
    ;(firstField ?? dialog)?.focus()

    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        onCloseRef.current()
        return
      }
      if (event.key !== 'Tab' || !dialog) {
        return
      }

      const items = Array.from(dialog.querySelectorAll(FOCUSABLE))
      if (items.length === 0) {
        event.preventDefault()
        dialog.focus()
        return
      }

      const first = items[0]
      const last = items[items.length - 1]
      const active = document.activeElement
      // Focus that is not inside the pop-up (for example after a click on the dark background)
      // is brought back in by the next Tab.
      const inside = dialog.contains(active)

      if (event.shiftKey && (!inside || active === first || active === dialog)) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && (!inside || active === last)) {
        event.preventDefault()
        first.focus()
      }
    }
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      opener?.focus?.()
    }
  }, [])

  return (
    <div className="modal-backdrop">
      <div
        ref={dialogRef}
        className="modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
      >
        <h2 id={titleId}>{title}</h2>
        {children}
      </div>
    </div>
  )
}