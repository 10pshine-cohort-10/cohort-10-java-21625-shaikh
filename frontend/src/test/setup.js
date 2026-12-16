import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'

// Runs after every test, so one test can never leak into the next.
afterEach(() => {
  cleanup() // removes anything a test drew on the pretend page
  sessionStorage.clear() // forgets any saved login token
})