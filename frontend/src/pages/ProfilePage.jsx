import { Link } from 'react-router'

export default function ProfilePage() {
  return (
    <main className="page">
      <h1>My profile</h1>
      <p>Your details will appear here.</p>
      <p>
        <Link to="/contacts">Back to contacts</Link>
      </p>
    </main>
  )
}