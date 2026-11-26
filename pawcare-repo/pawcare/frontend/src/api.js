export class ApiError extends Error {
  constructor(status, message, fieldErrors = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

let onSessionEnded = () => {}
export const setSessionEndedHandler = (handler) => { onSessionEnded = handler }

// The session token is in an HttpOnly cookie, so this code never sees or stores it.
export async function api(path, { method = 'GET', body } = {}) {
  let response
  try {
    response = await fetch(`/api${path}`, {
      method,
      credentials: 'same-origin',
      headers: {
        'X-Requested-With': 'PawCare',
        ...(body ? { 'Content-Type': 'application/json' } : {}),
      },
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check that it is running.')
  }
  if (response.status === 204) return null
  const data = await response.json().catch(() => null)
  if (!response.ok) {
    if (response.status === 401 && path !== '/auth/login') onSessionEnded()
    throw new ApiError(
      response.status,
      data?.message || 'Something went wrong. Please try again.',
      data?.fieldErrors || {},
    )
  }
  if (data === null) throw new ApiError(response.status, 'The server sent an invalid response.')
  return data
}
