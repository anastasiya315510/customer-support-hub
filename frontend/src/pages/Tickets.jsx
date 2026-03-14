import React, { useState, useEffect } from 'react'
import { useSelector } from 'react-redux'
import { getTickets, createTicket, updateTicketStatus } from '../api/client'

const STATUS_OPTIONS = ['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED']

export default function Tickets() {
  const role = useSelector((state) => state.auth.role)
  const canUpdateStatus = role === 'AGENT' || role === 'ADMIN'

  const [list, setList] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [search, setSearch] = useState('')
  const [form, setForm] = useState({ subject: '', description: '' })
  const [showForm, setShowForm] = useState(false)
  const [saving, setSaving] = useState(false)
  const [updatingStatusId, setUpdatingStatusId] = useState(null)

  const load = () => {
    setError(null)
    getTickets(search || undefined)
      .then(setList)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }

  useEffect(() => {
    load()
  }, [])

  const handleSearch = (e) => {
    e.preventDefault()
    setLoading(true)
    load()
  }

  const handleCreate = async (e) => {
    e.preventDefault()
    setError(null)
    setSaving(true)
    try {
      await createTicket(form.subject, form.description)
      setForm({ subject: '', description: '' })
      setShowForm(false)
      load()
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  const handleStatusChange = async (ticketId, newStatus) => {
    if (!canUpdateStatus) return
    setUpdatingStatusId(ticketId)
    try {
      const updated = await updateTicketStatus(ticketId, newStatus)
      setList((prev) => prev.map((t) => (t.id === ticketId ? { ...t, status: updated.status } : t)))
    } catch (err) {
      setError(err.message)
    } finally {
      setUpdatingStatusId(null)
    }
  }

  if (loading && list.length === 0) return <div className="card">Loading tickets…</div>

  return (
    <>
      <div className="card">
        <h2>Tickets</h2>
        {error && <div className="error">{error}</div>}
        <form onSubmit={handleSearch} style={{ display: 'flex', gap: '0.5rem', marginBottom: '1rem' }}>
          <input
            placeholder="Search (for agents)"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            style={{ marginBottom: 0, flex: 1 }}
          />
          <button type="submit" className="btn">Search</button>
        </form>
        {!showForm && (
          <button type="button" className="btn" onClick={() => setShowForm(true)}>New ticket</button>
        )}
        {showForm && (
          <form onSubmit={handleCreate} style={{ marginTop: '1rem' }}>
            <label>Subject</label>
            <input
              value={form.subject}
              onChange={(e) => setForm({ ...form, subject: e.target.value })}
              required
            />
            <label>Description</label>
            <textarea
              rows={4}
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              required
            />
            <div className="list-actions">
              <button type="submit" className="btn" disabled={saving}>
                {saving ? 'Creating…' : 'Create ticket'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => { setShowForm(false); setForm({ subject: '', description: '' }) }}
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
                <th>Subject</th>
                <th>Description</th>
                <th>Status</th>
                <th>Customer ID</th>
                <th>Created</th>
              </tr>
            </thead>
            <tbody>
              {list.map((t) => (
                <tr key={t.id}>
                  <td>{t.subject}</td>
                  <td>{t.description?.slice(0, 60)}{t.description?.length > 60 ? '…' : ''}</td>
                  <td>
                    {canUpdateStatus ? (
                      <select
                        value={t.status || 'OPEN'}
                        onChange={(e) => handleStatusChange(t.id, e.target.value)}
                        disabled={updatingStatusId === t.id}
                        style={{ minWidth: '8rem' }}
                      >
                        {STATUS_OPTIONS.map((s) => (
                          <option key={s} value={s}>{s.replace('_', ' ')}</option>
                        ))}
                      </select>
                    ) : (
                      <span>{t.status ? t.status.replace('_', ' ') : 'Open'}</span>
                    )}
                  </td>
                  <td>{t.customerId}</td>
                  <td>{t.createdAt ? new Date(t.createdAt).toLocaleDateString() : '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {list.length === 0 && <p style={{ color: 'var(--text-muted)' }}>No tickets.</p>}
      </div>
    </>
  )
}
