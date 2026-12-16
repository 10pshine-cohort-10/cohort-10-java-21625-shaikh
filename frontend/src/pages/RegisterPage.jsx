import { Link } from 'react-router'

export default function RegisterPage() {
  return (
    <main className="page">
      <h1>Create an account</h1>
      <p>The registration form comes next.</p>
      <p>
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </main>
  )
}