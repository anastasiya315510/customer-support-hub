import React, { useState, useEffect } from 'react'
import { useSelector } from 'react-redux'
import { getCustomers, createCustomer, updateCustomer, getCustomer, resetCustomerPassword } from '../api/client'

export default function Customers() {
  const role = useSelector((state) => state.auth.role)
  const canManageCustomers = role === 'AGENT' || role === 'ADMIN'

  const [list, setList] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [form, setForm] = useState({ name: '', email: '', username: '', password: '' })
  const [editingId, setEditingId] = useState(null)
  const [saving, setSaving] = useState(false)
  const [showForm, setShowForm] = useState(false)
  const [createdLogin, setCreatedLogin] = useState(null)
  const [resetCustomerId, setResetCustomerId] = useState(null)
  const [resetPasswordForm, setResetPasswordForm] = useState({ new: '', confirm: '' })
  const [resettingPassword, setResettingPassword] = useState(false)
  const [resetPasswordError, setResetPasswordError] = useState(null)

  const load = () => {
    setError(null)
    getCustomers()
      .then(setList)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }

  useEffect(() => {
    load()
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    setError(null)
    setCreatedLogin(null)
    setSaving(true)
    try {
      const body = { name: form.name, email: form.email }
      if (form.username.trim()) body.username = form.username.trim()
      if (form.password) body.password = form.password
      const created = await createCustomer(body)
      if (created.initialPassword != null) {
        setCreatedLogin({ username: created.username, initialPassword: created.initialPassword })
      }
      setForm({ name: '', email: '', username: '', password: '' })
      setShowForm(false)
      load()
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  const startEdit = (id) => {
    getCustomer(id).then((c) => {
      setForm({ name: c.name, email: c.email, username: '', password: '' })
      setEditingId(id)
    }).catch((err) => setError(err.message))
  }

  const handleUpdate = async (e) => {
    e.preventDefault()
    if (!editingId) return
    setError(null)
    setSaving(true)
    try {
      await updateCustomer(editingId, form.name, form.email)
      setEditingId(null)
      setForm({ name: '', email: '', username: '', password: '' })
      load()
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  const clearCreatedLogin = () => setCreatedLogin(null)

  const handleResetPassword = async (e) => {
    e.preventDefault()
    if (!resetCustomerId) return
    setResetPasswordError(null)
    if (resetPasswordForm.new !== resetPasswordForm.confirm) {
      setResetPasswordError('Passwords do not match')
      return
    }
    if (resetPasswordForm.new.length < 6) {
      setResetPasswordError('Password must be at least 6 characters')
      return
    }
    setResettingPassword(true)
    try {
      await resetCustomerPassword(resetCustomerId, resetPasswordForm.new)
      setResetCustomerId(null)
      setResetPasswordForm({ new: '', confirm: '' })
    } catch (err) {
      setResetPasswordError(err.message)
    } finally {
      setResettingPassword(false)
    }
  }

  if (loading) return <div className="card">Loading customers…</div>

  return (
    <>
      <div className="card">
        <h2>Customers</h2>
        {error && <div className="error">{error}</div>}
        {createdLogin && (
          <div className="card" style={{ marginBottom: '1rem', background: 'var(--green-100)', borderColor: 'var(--green-400)' }}>
            <strong>Login created – pass these to the customer (shown once):</strong>
            <p style={{ margin: '0.5rem 0' }}><strong>Username:</strong> {createdLogin.username}</p>
            <p style={{ margin: '0.5rem 0' }}><strong>Password:</strong> {createdLogin.initialPassword}</p>
            <button type="button" className="btn btn-secondary" onClick={clearCreatedLogin}>Dismiss</button>
          </div>
        )}
        {canManageCustomers && !showForm && !editingId && (
          <button type="button" className="btn" onClick={() => setShowForm(true)}>Add customer</button>
        )}
        {canManageCustomers && (showForm || editingId) && (
          <form onSubmit={editingId ? handleUpdate : handleCreate} style={{ marginTop: '1rem' }}>
            <label>Name</label>
            <input
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              required
            />
            <label>Email</label>
            <input
              type="email"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
              required
            />
            {!editingId && (
              <>
                <label>Username (optional)</label>
                <input
                  placeholder="Leave empty to derive from email"
                  value={form.username}
                  onChange={(e) => setForm({ ...form, username: e.target.value })}
                />
                <label>Password (optional)</label>
                <input
                  type="password"
                  placeholder="Leave empty to generate random password"
                  value={form.password}
                  onChange={(e) => setForm({ ...form, password: e.target.value })}
                />
              </>
            )}
            <div className="list-actions">
              <button type="submit" className="btn" disabled={saving}>
                {saving ? 'Saving…' : editingId ? 'Update' : 'Create'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => { setShowForm(false); setEditingId(null); setForm({ name: '', email: '', username: '', password: '' }); setCreatedLogin(null) }}
              >
                Cancel
              </button>
            </div>
          </form>
        )}
      </div>
      <div className="card">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Username</th>
                <th>Agent ID</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {list.map((c) => (
                <tr key={c.id}>
                  <td>{c.name}</td>
                  <td>{c.email}</td>
                  <td>{c.username || '—'}</td>
                  <td>{c.agentId}</td>
                  <td>
                    {canManageCustomers && (
                      <>
                        <button type="button" className="btn btn-secondary" onClick={() => startEdit(c.id)}>Edit</button>
                        {' '}
                        <button
                          type="button"
                          className="btn btn-secondary"
                          onClick={() => { setResetCustomerId(c.id); setResetPasswordForm({ new: '', confirm: '' }); setResetPasswordError(null) }}
                        >
                          Reset password
                        </button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {list.length === 0 && <p style={{ color: 'var(--text-muted)' }}>No customers yet.</p>}
      </div>
      {canManageCustomers && resetCustomerId != null && (
        <div className="card" style={{ marginTop: '1rem' }}>
          <h3>Reset customer password</h3>
          {resetPasswordError && <div className="error" style={{ marginBottom: '0.75rem' }}>{resetPasswordError}</div>}
          <form onSubmit={handleResetPassword}>
            <label>New password</label>
            <input
              type="password"
              value={resetPasswordForm.new}
              onChange={(e) => setResetPasswordForm({ ...resetPasswordForm, new: e.target.value })}
              required
              minLength={6}
            />
            <label>Confirm new password</label>
            <input
              type="password"
              value={resetPasswordForm.confirm}
              onChange={(e) => setResetPasswordForm({ ...resetPasswordForm, confirm: e.target.value })}
              required
              minLength={6}
            />
            <div className="list-actions" style={{ marginTop: '0.75rem' }}>
              <button type="submit" className="btn" disabled={resettingPassword}>
                {resettingPassword ? 'Resetting…' : 'Set new password'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => { setResetCustomerId(null); setResetPasswordForm({ new: '', confirm: '' }); setResetPasswordError(null) }}
              >
                Cancel
              </button>
            </div>
          </form>
        </div>
      )}
    </>
  )
}
