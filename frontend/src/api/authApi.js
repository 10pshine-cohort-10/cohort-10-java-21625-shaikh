import client from './client.js'

// An empty box means "not given", which the backend expects as null.
function clean(value) {
  const text = String(value ?? '').trim()
  return text === '' ? null : text
}

export async function register({ email, phone, password }) {
  const { data } = await client.post('/auth/register', {
    email: clean(email),
    phone: clean(phone),
    password,
  })
  return data
}

export async function login({ identifier, password }) {
  const { data } = await client.post('/auth/login', {
    identifier: String(identifier ?? '').trim(),
    password,
  })
  return data
}