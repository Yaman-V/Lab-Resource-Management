import { BrowserRouter, Routes, Route, Navigate, Link } from 'react-router-dom'
import { AuthProvider, useAuth } from './AuthContext'
import { useState } from 'react'
import ResourceListPage from './resources/ResourceListPage'
import ResourceDetailPage from './resources/ResourceDetailPage'
import ResourceManagementPage from './resources/ResourceManagementPage'
import MyReservationsPage from './reservations/MyReservationsPage'
import ReservationDetailPage from './reservations/ReservationDetailPage'
// Route guard: pass roles=[...] to restrict by role. The backend ALSO enforces roles; this is only UX.
import LabReservationsPage from './reservations/LabReservationsPage'
function Protected({ roles, children }) {
  const { user, loading } = useAuth()
  if (loading) return <p>Loading...</p>
  if (!user) return <Navigate to="/login" replace />
  if (roles && !roles.includes(user.role)) return <p>Not allowed.</p>
  return children
}

function Login() {
  const { login } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const submit = async e => {
    e.preventDefault()
    try { await login(email, password); window.location.href = '/' }
    catch { setError('Invalid credentials or blocked account') }
  }
  return (
    <form onSubmit={submit}>
      <h2>Login</h2>
      <input placeholder="email" value={email} onChange={e => setEmail(e.target.value)} />
      <input placeholder="password" type="password" value={password} onChange={e => setPassword(e.target.value)} />
      <button type="submit">Login</button>
      {error && <p>{error}</p>}
      <p><Link to="/resources">Browse resources</Link></p>
    </form>
  )
}

// Layout: slices add their links and routes here (small PRs, PM approves).
function Home() {
  const { user, logout } = useAuth()
  return (
    <div>
      <h2>Welcome {user.fullName} ({user.role})</h2>
      <nav> <Link to="/reservations">My reservations</Link><Link to="/">Home</Link> · <Link to="/resources">Browse resources</Link></nav>
      {['LAB_ADMIN', 'SYSTEM_ADMIN'].includes(user.role) && <p><Link to="/lab/resources">Manage resources</Link></p>}
      {['LAB_ADMIN', 'SYSTEM_ADMIN'].includes(user.role) && <p><Link to="/lab/reservations">Lab reservations</Link></p>}
      <button onClick={logout}>Logout</button>
    </div>
  )
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/resources" element={<ResourceListPage />} />
          <Route path="/resources/:id" element={<ResourceDetailPage />} />
          <Route path="/lab/resources" element={<Protected roles={['LAB_ADMIN', 'SYSTEM_ADMIN']}><ResourceManagementPage /></Protected>} />
          <Route path="/" element={<Protected><Home /></Protected>} />
          <Route path="/reservations" element={<Protected><MyReservationsPage /></Protected>} />
<Route path="/reservations/:id" element={<Protected><ReservationDetailPage /></Protected>} />
<Route path="/lab/reservations" element={<Protected roles={['LAB_ADMIN', 'SYSTEM_ADMIN']}><LabReservationsPage /></Protected>} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
