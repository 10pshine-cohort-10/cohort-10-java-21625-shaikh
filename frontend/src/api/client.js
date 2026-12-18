import axios from 'axios'

const TOKEN_KEY = 'cms.token'

// A request that gets no answer for this long fails, so screens can show an error
// and let the user try again instead of waiting forever.
const REQUEST_TIMEOUT_MS = 15000

// The login token is kept in memory and, when the browser allows it, in sessionStorage too.
// sessionStorage survives a page refresh but not closing the tab. The memory copy means a
// browser that blocks storage still sends the token until the page is refreshed.
let memoryToken = null

export function getStoredToken() {
  if (memoryToken !== null) {
    return memoryToken
  }
  try {
    return sessionStorage.getItem(TOKEN_KEY)
  } catch {
    return null
  }
}

export function storeToken(token) {
  memoryToken = token
  try {
    sessionStorage.setItem(TOKEN_KEY, token)
  } catch {
    // Blocked storage: the memory copy keeps the user logged in until the page is refreshed.
  }
}

export function clearToken() {
  memoryToken = null
  try {
    sessionStorage.removeItem(TOKEN_KEY)
  } catch {
    // Nothing to clear.
  }
}

// The login state registers a function here that runs when the server says we are not logged in.
let unauthorizedHandler = null

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

const client = axios.create({
  baseURL: '/api',
  timeout: REQUEST_TIMEOUT_MS,
  headers: { 'Content-Type': 'application/json' },
})

// Every request carries the token when there is one.
client.interceptors.request.use((config) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// A 401 from a protected call means the token is missing, wrong or expired.
// Login and register calls also answer 401 for bad credentials, so they are left alone.
client.interceptors.response.use(
  (response) => response,
  (error) => {
    const isAuthCall = error.config?.url?.startsWith('/auth/')
    if (error.response?.status === 401 && !isAuthCall && unauthorizedHandler) {
      unauthorizedHandler()
    }
    return Promise.reject(error)
  },
)

export default client