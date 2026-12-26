import { Fragment, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api from '../api'

function formatLabel(value) {
  return value.replace(/[A-Z]/g, letter => ` ${letter.toLowerCase()}`)
}

function formatValue(value) {
  return typeof value === 'string' ? value.replaceAll('_', ' ').toLowerCase() : value
}

export default function ResourceDetailPage() {
  const { id } = useParams()
  const [resource, setResource] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setResource(null)
    setLoading(true)
    setError('')
    api.get(`/resources/${id}`)
      .then(({ data }) => {
        if (active) setResource(data)
      })
      .catch(requestError => {
        if (active) {
          setError(requestError.response?.status === 404
            ? 'This resource was not found.'
            : 'Could not load this resource. Please try again later.')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => { active = false }
  }, [id])

  return (
    <main>
      <p><Link to="/resources">Back to resources</Link></p>
      {loading && <p role="status">Loading resource...</p>}
      {!loading && error && <p role="alert">{error}</p>}
      {!loading && resource && (
        <>
          <h1>{resource.name}</h1>
          <p><Link to={`/resources/${id}/book`}>Book this resource</Link></p>
          <p>{formatValue(resource.type)}</p>
          <p>Status: {formatValue(resource.status)}</p>
          {resource.description && <p>{resource.description}</p>}
          <dl>
            <dt>Location</dt><dd>{resource.location || 'Not specified'}</dd>
            <dt>Department ID</dt><dd>{resource.departmentId}</dd>
            {resource.capacity != null && <><dt>Capacity</dt><dd>{resource.capacity}</dd></>}
            <dt>Operating hours</dt><dd>{resource.openTime}–{resource.closeTime}</dd>
            {Object.entries(resource.typeDetails || {}).map(([key, value]) => value != null && (
              <Fragment key={key}>
                <dt>{formatLabel(key)}</dt>
                <dd>{value}</dd>
              </Fragment>
            ))}
          </dl>
        </>
      )}
    </main>
  )
}
