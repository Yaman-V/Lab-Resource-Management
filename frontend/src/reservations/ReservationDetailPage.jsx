import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api from '../api'

const format = time => (time ? time.replace('T', ' ').slice(0, 16) : '')
const label = status => status.replaceAll('_', ' ').toLowerCase()

export default function ReservationDetailPage() {
  const { id } = useParams()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get(`/reservations/${id}`)
      .then(response => setData(response.data))
      .catch(() => setError('Could not load this reservation.'))
  }, [id])

  const r = data?.reservation

  return (
    <main>
      <p><Link to="/reservations">Back to my reservations</Link></p>
      {error && <p role="alert">{error}</p>}
      {r && (
        <>
          <h1>{r.resourceName}</h1>
          <p>{format(r.startTime)} to {format(r.endTime)}</p>
          <p>Status: {label(r.status)}</p>
          <p>Purpose: {r.purpose}</p>
          {r.rejectionReason && <p>Rejection reason: {r.rejectionReason}</p>}
          <h2>History</h2>
          <ul>
            {data.history.map((h, i) => (
              <li key={i}>{format(h.changedAt)}: {label(h.status)}{h.note ? ` (${h.note})` : ''}</li>
            ))}
          </ul>
        </>
      )}
    </main>
  )
}
