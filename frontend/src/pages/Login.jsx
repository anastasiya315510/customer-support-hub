import React, { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useDispatch, useSelector } from 'react-redux'
import { login } from '../api/client'
import { setToken, setLoginError } from '../store/authSlice'

export default function Login() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const loginError = useSelector((state) => state.auth.loginError)

  const handleSubmit = async (e) => {
    e.preventDefault()
    dispatch(setLoginError(null))
    setLoading(true)
    try {
      const data = await login(username, password)
      dispatch(setToken(data.access_token))
      navigate('/profile')
    } catch (err) {
      dispatch(setLoginError(err.message))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-box">
        <h1>Customer Support Hub</h1>
        <form onSubmit={handleSubmit}>
          {loginError && <div className="error">{loginError}</div>}
          <label htmlFor="username">Username</label>
          <input
            id="username"
            type="text"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            placeholder="admin / agent1 / customer1"
            required
            autoComplete="username"
          />
          <label htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            autoComplete="current-password"
          />
          <button type="submit" className="btn" disabled={loading}>
            {loading ? 'Signing in…' : 'Sign in'}
          </button>
        </form>
      </div>
    </div>
  )
}
