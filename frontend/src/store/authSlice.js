import { createSlice } from '@reduxjs/toolkit'
import { getRoleFromToken } from '../utils/jwt'

const token = localStorage.getItem('token')

const authSlice = createSlice({
  name: 'auth',
  initialState: {
    token: token || null,
    role: token ? getRoleFromToken(token) : null,
    loginError: null,
  },
  reducers: {
    setToken(state, action) {
      state.token = action.payload
      state.role = action.payload ? getRoleFromToken(action.payload) : null
      state.loginError = null
      if (action.payload) localStorage.setItem('token', action.payload)
      else localStorage.removeItem('token')
    },
    setLoginError(state, action) {
      state.loginError = action.payload
    },
    logout(state) {
      state.token = null
      state.role = null
      state.loginError = null
      localStorage.removeItem('token')
    },
  },
})

export const { setToken, setLoginError, logout } = authSlice.actions
export default authSlice.reducer
