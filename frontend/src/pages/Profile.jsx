import React, { useState, useEffect } from 'react'
import { getProfile, updateProfile, changePassword } from '../api/client'

export default function Profile() {
  const [profile, setProfile] = useState({ name: '', email: '' })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(null)
  const [editing, setEditing] = useState(false)
  const [passwordForm, setPasswordForm] = useState({ current: '', new: '', confirm: '' })
  const [passwordSuccess, setPasswordSuccess] = useState(false)
  const [passwordError, setPasswordError] = useState(null)
  const [changingPassword, setChangingPassword] = useState(false)

  useEffect(() => {
    getProfile()
      .then(setProfile)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError(null)
    setSaving(true)
    try {
      const updated = await updateProfile(profile.name, profile.email)
      setProfile(updated)
      setEditing(false)
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  const handleChangePassword = async (e) => {
    e.preventDefault()
    setPasswordError(null)
    setPasswordSuccess(false)
    if (passwordForm.new !== passwordForm.confirm) {
      setPasswordError('New password and confirmation do not match')
      return
    }
    if (passwordForm.new.length < 6) {
      setPasswordError('New password must be at least 6 characters')
      return
    }
    setChangingPassword(true)
    try {
      await changePassword(passwordForm.current, passwordForm.new)
      setPasswordForm({ current: '', new: '', confirm: '' })
      setPasswordSuccess(true)
    } catch (err) {
      setPasswordError(err.message)
    } finally {
      setChangingPassword(false)
    }
  }

  if (loading) return <div className="card">Loading profile…</div>
  if (error) return <div className="card error">{error}</div>

  return (
    <div className="card">
      <h2>My profile</h2>
      {!editing ? (
        <>
          <p><strong>Name:</strong> {profile.name || '—'}</p>
          <p><strong>Email:</strong> {profile.email || '—'}</p>
          <button type="button" className="btn" onClick={() => setEditing(true)}>Edit</button>
        </>
      ) : (
        <form onSubmit={handleSubmit}>
          {error && <div className="error">{error}</div>}
          <label htmlFor="name">Name</label>
          <input
            id="name"
            value={profile.name}
            onChange={(e) => setProfile({ ...profile, name: e.target.value })}
            required
          />
          <label htmlFor="email">Email</label>
          <input
            id="email"
            type="email"
            value={profile.email}
            onChange={(e) => setProfile({ ...profile, email: e.target.value })}
            required
          />
          <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.75rem' }}>
            <button type="submit" className="btn" disabled={saving}>{saving ? 'Saving…' : 'Save'}</button>
            <button type="button" className="btn btn-secondary" onClick={() => setEditing(false)}>Cancel</button>
          </div>
        </form>
      )}
      <hr style={{ margin: '1.5rem 0', border: 'none', borderTop: '1px solid var(--border)' }} />
      <h3>Change password</h3>
      {passwordSuccess && <div className="success" style={{ marginBottom: '0.75rem' }}>Password updated successfully.</div>}
      {passwordError && <div className="error" style={{ marginBottom: '0.75rem' }}>{passwordError}</div>}
      <form onSubmit={handleChangePassword}>
        <label htmlFor="current-password">Current password</label>
        <input
          id="current-password"
          type="password"
          value={passwordForm.current}
          onChange={(e) => setPasswordForm({ ...passwordForm, current: e.target.value })}
          required
        />
        <label htmlFor="new-password">New password</label>
        <input
          id="new-password"
          type="password"
          value={passwordForm.new}
          onChange={(e) => setPasswordForm({ ...passwordForm, new: e.target.value })}
          required
          minLength={6}
        />
        <label htmlFor="confirm-password">Confirm new password</label>
        <input
          id="confirm-password"
          type="password"
          value={passwordForm.confirm}
          onChange={(e) => setPasswordForm({ ...passwordForm, confirm: e.target.value })}
          required
          minLength={6}
        />
        <button type="submit" className="btn" disabled={changingPassword} style={{ marginTop: '0.75rem' }}>
          {changingPassword ? 'Updating…' : 'Change password'}
        </button>
      </form>
    </div>
  )
}
