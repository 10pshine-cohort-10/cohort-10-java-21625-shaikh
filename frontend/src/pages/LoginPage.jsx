import { Link } from 'react-router'

export default function LoginPage() {
  return (
    <main className="page">
      <h1>Log in</h1>
      <p>The login form comes next.</p>
      <p>
        No account yet? <Link to="/register">Register</Link>
      </p>
    </main>
  )
}