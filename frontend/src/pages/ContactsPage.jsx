import { Link } from 'react-router'

export default function ContactsPage() {
  return (
    <main className="page">
      <h1>Contacts</h1>
      <p>Your contact list will appear here.</p>
      <p>
        <Link to="/profile">My profile</Link>
      </p>
    </main>
  )
}