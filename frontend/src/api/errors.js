const FALLBACK_MESSAGE = 'Something went wrong. Please try again.'

/**
 * Turns whatever went wrong with a request into something a screen can show.
 * Our backend answers errors as { message, validationErrors: { fieldName: "text" } }.
 */
export function toApiError(error) {
  const response = error?.response

  if (!response) {
    return {
      status: null,
      message: 'Cannot reach the server. Please check your connection and try again.',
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