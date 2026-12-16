const FALLBACK_MESSAGE = 'Something went wrong. Please try again.'
const UNREACHABLE_MESSAGE = 'Cannot reach the server. Please check your connection and try again.'

// A proxy or gateway answers 502, 503 or 504 when the backend behind it is down.
const GATEWAY_STATUSES = [502, 503, 504]

/**
 * Turns whatever went wrong with a request into something a screen can show.
 * Our backend answers errors as { message, validationErrors: { fieldName: "text" } }.
 */
export function toApiError(error) {
  const response = error?.response

  if (!response || GATEWAY_STATUSES.includes(response.status)) {
    return {
      status: response?.status ?? null,
      message: UNREACHABLE_MESSAGE,
      fieldErrors: {},
    }
  }

  const data = response.data
  const hasBody = data !== null && typeof data === 'object'

  return {
    status: response.status,
    message: (hasBody && data.message) || FALLBACK_MESSAGE,
    fieldErrors: (hasBody && data.validationErrors) || {},
  }
}