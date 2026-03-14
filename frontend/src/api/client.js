const BASE = ''

function getToken() {
  return localStorage.getItem('token')
}

export async function login(username, password) {
  const form = new URLSearchParams()
  form.set('grant_type', 'password')
  form.set('username', username)
  form.set('password', password)
  const res = await fetch(`${BASE}/oauth2/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: form.toString(),
  })
  if (!res.ok) {
    const err = await res.json().catch(() => ({}))
    const msg = err.error_description || err.message || 'Login failed'
    const validation = err.validationErrors?.length ? '\n' + err.validationErrors.join(', ') : ''
    throw new Error(msg + validation)
  }
  return res.json()
}

function authHeaders() {
  const token = getToken()
  return token ? { Authorization: `Bearer ${token}` } : {}
}

async function handleResponse(res) {
  if (!res.ok) {
    const err = await res.json().catch(() => ({}))
    const msg = err.message || err.error || `Request failed: ${res.status}`
    const validation = err.validationErrors?.length ? '\n' + err.validationErrors.join(', ') : ''
    throw new Error(msg + validation)
  }
  if (res.status === 204) return undefined
  return res.json()
}

export async function getProfile() {
  const res = await fetch(`${BASE}/api/profile`, { headers: authHeaders() })
  return handleResponse(res)
}

export async function updateProfile(name, email) {
  const res = await fetch(`${BASE}/api/profile`, {
    method: 'PUT',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, email }),
  })
  return handleResponse(res)
}

export async function changePassword(currentPassword, newPassword) {
  const res = await fetch(`${BASE}/api/profile/password`, {
    method: 'PUT',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ currentPassword, newPassword }),
  })
  return handleResponse(res)
}

export async function getCustomers() {
  const res = await fetch(`${BASE}/api/customers`, { headers: authHeaders() })
  return handleResponse(res)
}

export async function getCustomer(id) {
  const res = await fetch(`${BASE}/api/customers/${id}`, { headers: authHeaders() })
  return handleResponse(res)
}

export async function createCustomer(body, agentId) {
  const url = agentId != null ? `${BASE}/api/customers?agentId=${agentId}` : `${BASE}/api/customers`
  const res = await fetch(url, {
    method: 'POST',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  return handleResponse(res)
}

export async function updateCustomer(id, name, email) {
  const res = await fetch(`${BASE}/api/customers/${id}`, {
    method: 'PUT',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, email }),
  })
  return handleResponse(res)
}

export async function resetCustomerPassword(id, newPassword) {
  const res = await fetch(`${BASE}/api/customers/${id}/reset-password`, {
    method: 'PUT',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ newPassword }),
  })
  return handleResponse(res)
}

export async function getTickets(search) {
  const url = search ? `${BASE}/api/tickets?search=${encodeURIComponent(search)}` : `${BASE}/api/tickets`
  const res = await fetch(url, { headers: authHeaders() })
  return handleResponse(res)
}

export async function getTicket(id) {
  const res = await fetch(`${BASE}/api/tickets/${id}`, { headers: authHeaders() })
  return handleResponse(res)
}

export async function createTicket(subject, description) {
  const res = await fetch(`${BASE}/api/tickets`, {
    method: 'POST',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ subject, description }),
  })
  return handleResponse(res)
}

export async function updateTicketStatus(id, status) {
  const res = await fetch(`${BASE}/api/tickets/${id}/status`, {
    method: 'PATCH',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ status }),
  })
  return handleResponse(res)
}
