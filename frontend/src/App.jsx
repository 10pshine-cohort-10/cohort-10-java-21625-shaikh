import { Navigate, Route, Routes } from 'react-router'
import ContactsPage from './pages/ContactsPage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import ProfilePage from './pages/ProfilePage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/contacts" element={<ContactsPage />} />
      <Route path="/profile" element={<ProfilePage />} />
      <Route path="/" element={<Navigate to="/contacts" replace />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}