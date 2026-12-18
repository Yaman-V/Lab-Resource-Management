import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../api'

function formatValue(value) {
  return value.replaceAll('_', ' ').toLowerCase()
}

export default function ResourceListPage() {
  const [resources, setResources] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let active = true
    api.get('/resources')
      .then(({ data }) => {
        if (active) setResources(data)
      })
      .catch(() => {
        if (active) setError(true)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => { active = false }
  }, [])

  return (
    <main>
      <h1>Resources</h1>
      <p><Link to="/">Home</Link></p>
      {loading && <p role="status">Loading resources...</p>}
      {error && <p role="alert">Could not load resources. Please try again later.</p>}
      {!loading && !error && resources.length === 0 && <p>No resources are currently listed.</p>}
      {!loading && !error && resources.length > 0 && (
        <ul>
          {resources.map(resource => (
            <li key={resource.id}>
              <h2><Link to={`/resources/${resource.id}`}>{resource.name}</Link></h2>
              <p>{formatValue(resource.type)} · {resource.location || 'Location not specified'}</p>
              <p>Status: {formatValue(resource.status)}</p>
              {resource.description && <p>{resource.description}</p>}
            </li>
          ))}
        </ul>
      )}
    </main>
  )
}
