import React from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { useSelector } from 'react-redux'
import Layout from './components/Layout'
import Login from './pages/Login'
import Profile from './pages/Profile'
import Customers from './pages/Customers'
import Tickets from './pages/Tickets'

function PrivateRoute({ children }) {
  const token = useSelector((state) => state.auth.token)
  if (!token) return <Navigate to="/login" replace />
  return children
}

function AgentOrAdminOnlyRoute({ children }) {
  const role = useSelector((state) => state.auth.role)
  if (role !== 'AGENT' && role !== 'ADMIN') return <Navigate to="/profile" replace />
  return children
}

export default function App() {
  return (
    <div className="app">
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route
          path="/*"
          element={
            <PrivateRoute>
              <Layout>
                <Routes>
                  <Route path="/" element={<Navigate to="/profile" replace />} />
                  <Route path="/profile" element={<Profile />} />
                  <Route path="/customers" element={<AgentOrAdminOnlyRoute><Customers /></AgentOrAdminOnlyRoute>} />
                  <Route path="/tickets" element={<Tickets />} />
                </Routes>
              </Layout>
            </PrivateRoute>
          }
        />
      </Routes>
    </div>
  )
}
