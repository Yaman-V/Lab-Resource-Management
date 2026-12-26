import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../api'

const format = time => time.replace('T', ' ').slice(0, 16)

// The backend enforces this too; here it only decides whether to show the button.
const canCancel = r => ['PENDING_APPROVAL', 'APPROVED'].includes(r.status) && new Date(r.startTime) > new Date()

export default function MyReservationsPage() {
  const [items, setItems] = useState(null)
  const [error, setError] = useState('')

  const load = () => api.get('/reservations')
    .then(({ data }) => setItems(data))
    .catch(() => setError('Could not load your reservations.'))

  useEffect(() => { load() }, [])

  const cancel = async id => {
    if (!window.confirm('Cancel this reservation?')) return
    setError('')
    try {
      await api.post(`/reservations/${id}/cancel`)
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Could not cancel.')
    }
    load()
  }

  return (
    <main>
      <p><Link to="/">Home</Link></p>
      <h1>My reservations</h1>
      {error && <p role="alert">{error}</p>}
      {!items && !error && <p role="status">Loading...</p>}
      {items?.length === 0 && <p>You have no reservations yet.</p>}
      {items?.length > 0 && (
        <table>
          <thead><tr><th>Resource</th><th>From</th><th>To</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {items.map(r => (
              <tr key={r.id}>
                <td><Link to={`/reservations/${r.id}`}>{r.resourceName}</Link></td>
                <td>{format(r.startTime)}</td>
                <td>{format(r.endTime)}</td>
                <td>{r.status.replaceAll('_', ' ').toLowerCase()}</td>
                <td>{canCancel(r) && <button onClick={() => cancel(r.id)}>Cancel</button>}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  )
}
