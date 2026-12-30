import client from './client.js'

// The logged-in user's own details. There is no id: the token says who is asking.
export async function getProfile() {
  const { data } = await client.get('/users/me')
  return data
}

// Passwords are sent exactly as typed. Trimming one would silently change it.
// The backend answers 204 with no body, so there is nothing to return.
export async function changePassword({ currentPassword, newPassword }) {
  await client.put('/users/me/password', { currentPassword, newPassword })
}