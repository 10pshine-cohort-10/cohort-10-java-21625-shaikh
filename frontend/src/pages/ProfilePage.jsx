import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { toApiError } from '../api/errors.js'
import { changePassword, getProfile } from '../api/usersApi.js'
import ChangePasswordForm from '../components/ChangePasswordForm.jsx'
import Modal from '../components/Modal.jsx'
import './ProfilePage.css'

// Shown in UTC, so the same day appears wherever the user is.
function formatDate(isoText) {
  return new Date(isoText).toLocaleDateString('en-US', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    timeZone: 'UTC',
  })
}

export default function ProfilePage() {
  const [state, setState] = useState({ status: 'loading', profile: null, message: '' })
  // Goes up by one for every "Try again", which makes the effect below run again.
  const [attempt, setAttempt] = useState(0)
  const [changing, setChanging] = useState(false)
  const [notice, setNotice] = useState('')

  useEffect(() => {
    // If the page is left or asks again before an answer arrives, the old answer is ignored.
    let ignore = false
    getProfile()
      .then((profile) => {
        if (!ignore) {
          setState({ status: 'ready', profile, message: '' })
        }
      })
      .catch((error) => {
        if (!ignore) {
          setState({ status: 'error', profile: null, message: toApiError(error).message })
        }
      })
    return () => {
      ignore = true
    }
  }, [attempt])

  function retry() {
    setState({ status: 'loading', profile: null, message: '' })
    setAttempt((previous) => previous + 1)
  }

  function openChangePassword() {
    setNotice('')
    setChanging(true)
  }

  // If this fails, the error goes back to the form, which shows it and stays open.
  async function handleChangePassword(values) {
    await changePassword(values)
    setChanging(false)
    setNotice('Password changed.')
  }

  const { status, profile, message } = state

  return (
    <main className="page">
      <h1>My profile</h1>

      {notice && (
        <p role="status" className="profile-notice">
          {notice}
        </p>
      )}

      {status === 'loading' && <p role="status">Loading your profile...</p>}

      {status === 'error' && (
        <div className="profile-error">
          <p role="alert">{message}</p>
          <button type="button" onClick={retry}>
            Try again
          </button>
        </div>
      )}

      {status === 'ready' && (
        <>
          <dl className="profile-details">
            <dt>Email</dt>
            <dd>{profile.email ?? 'Not provided'}</dd>
            <dt>Phone</dt>
            <dd>{profile.phone ?? 'Not provided'}</dd>
            <dt>Member since</dt>
            <dd>{formatDate(profile.createdAt)}</dd>
          </dl>
          <button type="button" onClick={openChangePassword}>
            Change password
          </button>
        </>
      )}

      {changing && (
        <Modal title="Change password" onClose={() => setChanging(false)}>
          <ChangePasswordForm
            onSubmit={handleChangePassword}
            onCancel={() => setChanging(false)}
          />
        </Modal>
      )}

      <p>
        <Link to="/contacts">Back to contacts</Link>
      </p>
    </main>
  )
}