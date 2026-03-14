/**
 * Decode JWT payload without verification (for client-side role display only).
 * API still validates the token.
 */
export function getPayloadFromToken(token) {
  if (!token || typeof token !== 'string') return null
  try {
    const parts = token.split('.')
    if (parts.length !== 3) return null
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = atob(base64)
    return JSON.parse(json)
  } catch {
    return null
  }
}

export function getRoleFromToken(token) {
  const payload = getPayloadFromToken(token)
  return payload?.role ?? null
}
