import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api from '../api'

// Local date as yyyy-mm-dd (toISOString would give the UTC date).
function today() {
  const d = new Date()
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}
function timeSlots(open, close) {
  const toMinutes = t => Number(t.slice(0, 2)) * 60 + Number(t.slice(3, 5))
  const pad = n => String(n).padStart(2, '0')
  const slots = []
  for (let m = toMinutes(open); m <= toMinutes(close); m += 30) {
    slots.push(`${pad(Math.floor(m / 60))}:${pad(m % 60)}`)
  }
  return slots
}
export default function ReservationForm() {
  const { id } = useParams()
  const [resource, setResource] = useState(null)
  const [date, setDate] = useState('')
  const [start, setStart] = useState('')
  const [end, setEnd] = useState('')
  const [purpose, setPurpose] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    api.get(`/resources/${id}`)
      .then(({ data }) => setResource(data))
      .catch(() => setError('Could not load this resource.'))
  }, [id])

  // The backend checks every booking rule; the form only catches the obvious mistakes.
  const submit = async e => {
    e.preventDefault()
    setError('')
    setSuccess('')
    if (end <= start) {
      setError('End time must be after start time.')
      return
    }
    setSaving(true)
    try {
      const { data } = await api.post('/reservations', {
        resourceId: Number(id),
        startTime: `${date}T${start}:00`,
        endTime: `${date}T${end}:00`,
        purpose,
      })
      setSuccess(`Request #${data.id} sent. It is waiting for approval.`)
    } catch (requestError) {
      const body = requestError.response?.data
      setError([body?.message, ...(body?.details || [])].filter(Boolean).join(' ')
        || 'Could not send the request.')
    } finally {
      setSaving(false)
    }
  }
    const slots = resource ? timeSlots(resource.openTime, resource.closeTime) : []
  return (
    <main>
      <p><Link to={`/resources/${id}`}>Back to resource</Link></p>
      <h1>Book {resource?.name}</h1>
      {resource && <p>Open {resource.openTime}–{resource.closeTime}. Use 30-minute steps.</p>}
      <form onSubmit={submit}>
        <p><label>Date <input type="date" min={today()} value={date} onChange={e => setDate(e.target.value)} required /></label></p>
                <p><label>From <select value={start} onChange={e => setStart(e.target.value)} required>
          <option value="">Choose</option>
          {slots.map(t => <option key={t}>{t}</option>)}
        </select></label></p>
        <p><label>To <select value={end} onChange={e => setEnd(e.target.value)} required>
          <option value="">Choose</option>
          {slots.map(t => <option key={t}>{t}</option>)}
        </select></label></p>
        <p><label>Purpose <textarea value={purpose} onChange={e => setPurpose(e.target.value)} required /></label></p>
        <button type="submit" disabled={saving}>{saving ? 'Sending...' : 'Request booking'}</button>
      </form>
      {error && <p role="alert">{error}</p>}
      {success && <p role="status">{success}</p>}
    </main>
  )
}
