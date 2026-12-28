import client from './client.js'

// An empty box means "not given", which the backend expects as null.
function clean(value) {
  const text = String(value ?? '').trim()
  return text === '' ? null : text
}

/**
 * Turns the values of a contact form into the body the backend expects.
 * Rows with an empty email or phone box are left out, so a half-filled form still works.
 * Note there is no owner id here: the backend takes the owner from the login token.
 */
function toRequestBody({ firstName, lastName, title, emails, phones }) {
  return {
    firstName: String(firstName ?? '').trim(),
    lastName: String(lastName ?? '').trim(),
    title: clean(title),
    emails: (emails ?? [])
      .filter((row) => clean(row.address) !== null)
      .map((row) => ({ address: clean(row.address), label: row.label })),
    phones: (phones ?? [])
      .filter((row) => clean(row.number) !== null)
      .map((row) => ({ number: clean(row.number), label: row.label })),
  }
}

// Pages count from 0, as in the backend. A blank search is not sent at all.
export async function listContacts({ page = 0, size = 10, search = '' } = {}) {
  const params = { page, size }
  const term = clean(search)
  if (term !== null) {
    params.search = term
  }
  const { data } = await client.get('/contacts', { params })
  return data
}

export async function getContact(id) {
  const { data } = await client.get(`/contacts/${encodeURIComponent(id)}`)
  return data
}

export async function createContact(values) {
  const { data } = await client.post('/contacts', toRequestBody(values))
  return data
}

export async function updateContact(id, values) {
  const { data } = await client.put(`/contacts/${encodeURIComponent(id)}`, toRequestBody(values))
  return data
}

export async function deleteContact(id) {
  await client.delete(`/contacts/${encodeURIComponent(id)}`)
}