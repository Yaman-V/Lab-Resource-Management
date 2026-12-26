import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../api'

const format = time => time.replace('T', ' ').slice(0, 16)

export default function LabReservationsPage() {
  const [items, setItems] = useState(null)
  const [error, setError] = useState('')

  const load = () => api.get('/lab/reservations')
    .then(({ data }) => setItems(data))
    .catch(() => setError('Could not load reservations.'))

  useEffect(() => { load() }, [])

  const act = async (url, body) => {
    setError('')
    try {
      await api.post(url, body)
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'The action failed.')
    }
    load()
  }

  const reject = id => {
    const reason = window.prompt('Reason for rejection:')
    if (reason?.trim()) act(`/lab/reservations/${id}/reject`, { reason })
  }

  return (
    <main>
      <p><Link to="/">Home</Link></p>
      <h1>Lab reservations</h1>
      {error && <p role="alert">{error}</p>}
      {!items && !error && <p role="status">Loading...</p>}
      {items?.length === 0 && <p>No reservations.</p>}
      {items?.length > 0 && (
        <table>
          <thead><tr><th>Resource</th><th>User</th><th>From</th><th>To</th><th>Purpose</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            {items.map(r => (
              <tr key={r.id}>
                <td>{r.resourceName}</td>
                <td>{r.userName}</td>
                <td>{format(r.startTime)}</td>
                <td>{format(r.endTime)}</td>
                <td>{r.purpose}</td>
                <td>{r.status.replaceAll('_', ' ').toLowerCase()}</td>
                                <td>
                  {r.status === 'PENDING_APPROVAL' && <>
                    <button onClick={() => act(`/lab/reservations/${r.id}/approve`)}>Approve</button>
                    <button onClick={() => reject(r.id)}>Reject</button>
                  </>}
                  {['PENDING_APPROVAL', 'APPROVED'].includes(r.status) &&
                    <button onClick={() => window.confirm('Cancel this reservation?') && act(`/reservations/${r.id}/cancel`)}>Cancel</button>}
                  {r.status === 'APPROVED' && new Date(r.startTime) <= new Date() &&
                    <button onClick={() => act(`/lab/reservations/${r.id}/complete`)}>Complete</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  )
}
