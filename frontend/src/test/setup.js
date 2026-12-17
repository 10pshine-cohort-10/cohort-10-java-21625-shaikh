import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'
import { clearToken } from '../api/client.js'

// Runs after every test, so one test can never leak into the next.
afterEach(() => {
  cleanup() // removes anything a test drew on the pretend page
  clearToken() // forgets the login token, both the memory copy and the saved one
  sessionStorage.clear()
})