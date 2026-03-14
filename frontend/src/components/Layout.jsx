import React from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useDispatch, useSelector } from 'react-redux'
import { logout } from '../store/authSlice'

export default function Layout({ children }) {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const role = useSelector((state) => state.auth.role)
  const canManageCustomers = role === 'AGENT' || role === 'ADMIN'

  const handleLogout = () => {
    dispatch(logout())
    navigate('/login')
  }

  return (
    <>
      <nav className="nav">
        <div className="brand">Customer Support Hub</div>
        <div className="user">
          <Link to="/profile">Profile</Link>
          {canManageCustomers && <Link to="/customers">Customers</Link>}
          <Link to="/tickets">Tickets</Link>
          <button type="button" onClick={handleLogout}>Logout</button>
        </div>
      </nav>
      <main className="main">
        {children}
      </main>
    </>
  )
}
