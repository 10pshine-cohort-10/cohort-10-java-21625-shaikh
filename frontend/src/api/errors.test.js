import { describe, expect, it } from 'vitest'
import { toApiError } from './errors.js'

const UNREACHABLE = 'Cannot reach the server. Please check your connection and try again.'
const FALLBACK = 'Something went wrong. Please try again.'

function failure(status, data) {
  return { response: { status, data } }
}

describe('toApiError', () => {
  it('reads the message and the field errors from the backend error body', () => {
    const error = failure(400, {
      message: 'Validation failed',
      validationErrors: { email: 'must be a well-formed email address' },
    })

    expect(toApiError(error)).toEqual({
      status: 400,
      message: 'Validation failed',
      fieldErrors: { email: 'must be a well-formed email address' },
    })
  })

  it('keeps the backend message for an ordinary error such as a duplicate email', () => {
    const result = toApiError(failure(409, { message: 'Email is already registered' }))

    expect(result.status).toBe(409)
    expect(result.message).toBe('Email is already registered')
    expect(result.fieldErrors).toEqual({})
  })

  it('says the server cannot be reached when there is no response at all', () => {
    expect(toApiError(new Error('Network Error'))).toEqual({
      status: null,
      message: UNREACHABLE,
      fieldErrors: {},
    })
  })

  it.each([502, 503, 504])('treats a %i from a proxy or gateway as an unreachable server', (status) => {
    expect(toApiError(failure(status, 'Bad Gateway'))).toEqual({
      status,
      message: UNREACHABLE,
      fieldErrors: {},
    })
  })

  it('falls back to a generic message when the body has no message', () => {
    expect(toApiError(failure(500, {})).message).toBe(FALLBACK)
  })

  it('copes with a body that is plain text instead of JSON', () => {
    const result = toApiError(failure(500, '<html>Internal Server Error</html>'))

    expect(result.message).toBe(FALLBACK)
    expect(result.fieldErrors).toEqual({})
  })

  it('copes with being given nothing at all', () => {
    expect(toApiError(undefined).message).toBe(UNREACHABLE)
  })
})