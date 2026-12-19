import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../api'
import { useAuth } from '../AuthContext'

const typeFields = {
  LABORATORY: [
    ['labNumber', 'Lab number'],
    ['labSupervisor', 'Lab supervisor'],
    ['availableWorkstations', 'Available workstations', 'number'],
    ['supportedActivities', 'Supported activities', 'textarea'],
  ],
  COMPUTER_WORKSTATION: [
    ['computerSpecifications', 'Computer specifications', 'textarea'],
    ['installedSoftware', 'Installed software', 'textarea'],
    ['operatingSystem', 'Operating system'],
  ],
  SCIENTIFIC_EQUIPMENT: [
    ['equipmentModel', 'Equipment model'],
    ['equipmentSerialNumber', 'Serial number'],
    ['usageInstructions', 'Usage instructions', 'textarea'],
    ['requiredTraining', 'Required training', 'textarea'],
  ],
  MEETING_ROOM: [
    ['roomNumber', 'Room number'],
    ['seatingCapacity', 'Seating capacity', 'number'],
    ['availableFacilities', 'Available facilities', 'textarea'],
  ],
}

const emptyForm = () => ({
  type: 'LABORATORY',
  name: '',
  description: '',
  departmentId: '',
  location: '',
  capacity: '',
  openTime: '08:00',
  closeTime: '18:00',
  labNumber: '',
  labSupervisor: '',
  availableWorkstations: '',
  supportedActivities: '',
  computerSpecifications: '',
  installedSoftware: '',
  operatingSystem: '',
  equipmentModel: '',
  equipmentSerialNumber: '',
  usageInstructions: '',
  requiredTraining: '',
  roomNumber: '',
  seatingCapacity: '',
  availableFacilities: '',
})

function nullableNumber(value) {
  return value === '' || value == null ? null : Number(value)
}

function errorMessage(error) {
  const apiError = error.response?.data
  if (Array.isArray(apiError?.details) && apiError.details.length > 0) {
    return `${apiError.message}: ${apiError.details.join('; ')}`
  }
  return apiError?.message || 'The request failed. Please try again.'
}

export default function ResourceManagementPage() {
  const { user } = useAuth()
  const [resources, setResources] = useState([])
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState(null)
  const [maintenanceResource, setMaintenanceResource] = useState(null)
  const [maintenanceWindows, setMaintenanceWindows] = useState([])
  const [maintenanceForm, setMaintenanceForm] = useState({ startTime: '', endTime: '', reason: '' })
  const [maintenanceLoading, setMaintenanceLoading] = useState(false)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const refresh = async () => {
    setError('')
    try {
      const { data } = await api.get('/lab/resources')
      setResources(data)
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    refresh()
  }, [])

  const updateForm = event => {
    const { name, value } = event.target
    setForm(current => ({ ...current, [name]: value }))
  }

  const startEdit = async id => {
    setError('')
    setNotice('')
    try {
      const { data: resource } = await api.get(`/lab/resources/${id}`)
      setEditingId(id)
      setForm({
        ...emptyForm(),
        ...resource,
        ...resource.typeDetails,
        openTime: resource.openTime.slice(0, 5),
        closeTime: resource.closeTime.slice(0, 5),
        departmentId: String(resource.departmentId),
      })
    } catch (requestError) {
      setError(errorMessage(requestError))
    }
  }

  const cancelEdit = () => {
    setEditingId(null)
    setForm(emptyForm())
    setError('')
  }

  const submit = async event => {
    event.preventDefault()
    setSaving(true)
    setError('')
    setNotice('')
    const typeSpecificFields = Object.fromEntries(
      typeFields[form.type].map(([name, , inputType]) => [
        name,
        inputType === 'number' ? nullableNumber(form[name]) : form[name] || null,
      ]),
    )
    const request = {
      type: form.type,
      name: form.name,
      description: form.description,
      departmentId: user.role === 'SYSTEM_ADMIN' || editingId
        ? nullableNumber(form.departmentId)
        : null,
      location: form.location,
      capacity: nullableNumber(form.capacity),
      openTime: form.openTime,
      closeTime: form.closeTime,
      ...typeSpecificFields,
    }
    try {
      if (editingId) {
        await api.put(`/lab/resources/${editingId}`, request)
        setNotice('Resource updated.')
      } else {
        await api.post('/lab/resources', request)
        setNotice('Resource created.')
      }
      cancelEdit()
      await refresh()
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setSaving(false)
    }
  }

  const deleteResource = async resource => {
    if (!window.confirm(`Soft-delete "${resource.name}"?`)) return
    setError('')
    setNotice('')
    try {
      await api.delete(`/lab/resources/${resource.id}`)
      setNotice('Resource deleted.')
      if (editingId === resource.id) cancelEdit()
      await refresh()
    } catch (requestError) {
      setError(errorMessage(requestError))
    }
  }

  const changeStatus = async (resource, action) => {
    setError('')
    setNotice('')
    try {
      await api.post(`/lab/resources/${resource.id}/${action}`)
      setNotice('Resource status updated.')
      await refresh()
    } catch (requestError) {
      setError(errorMessage(requestError))
    }
  }

  const showMaintenance = async resource => {
    if (maintenanceResource?.id === resource.id) {
      setMaintenanceResource(null)
      setMaintenanceWindows([])
      return
    }
    setMaintenanceResource(resource)
    setMaintenanceWindows([])
    setMaintenanceLoading(true)
    setError('')
    try {
      const { data } = await api.get(`/lab/resources/${resource.id}/maintenance`)
      setMaintenanceWindows(data)
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setMaintenanceLoading(false)
    }
  }

  const submitMaintenance = async event => {
    event.preventDefault()
    if (!maintenanceResource) return
    setSaving(true)
    setError('')
    setNotice('')
    try {
      const { id } = maintenanceResource
      await api.post(`/lab/resources/${id}/maintenance`, {
        ...maintenanceForm,
        reason: maintenanceForm.reason || null,
      })
      setNotice('Maintenance window scheduled.')
      setMaintenanceForm({ startTime: '', endTime: '', reason: '' })
      const { data } = await api.get(`/lab/resources/${id}/maintenance`)
      setMaintenanceWindows(data)
      await refresh()
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setSaving(false)
    }
  }

  const deleteMaintenance = async maintenanceWindow => {
    if (!maintenanceResource) return
    if (!window.confirm('Delete this maintenance window?')) return
    setError('')
    setNotice('')
    try {
      const { id } = maintenanceResource
      await api.delete(`/lab/resources/${id}/maintenance/${maintenanceWindow.id}`)
      setNotice('Maintenance window deleted.')
      const { data } = await api.get(`/lab/resources/${id}/maintenance`)
      setMaintenanceWindows(data)
      await refresh()
    } catch (requestError) {
      setError(errorMessage(requestError))
    }
  }

  return (
    <main>
      <h1>Manage resources</h1>
      <p><Link to="/">Home</Link> · <Link to="/resources">Public catalog</Link></p>
      {error && <p role="alert">{error}</p>}
      {notice && <p role="status">{notice}</p>}
      <section>
        <h2>{editingId ? 'Edit resource' : 'Create resource'}</h2>
        <form onSubmit={submit}>
          <label>
            Type
            <select
              name="type"
              value={form.type}
              onChange={updateForm}
              disabled={Boolean(editingId)}
            >
              <option value="LABORATORY">Laboratory</option>
              <option value="COMPUTER_WORKSTATION">Computer workstation</option>
              <option value="SCIENTIFIC_EQUIPMENT">Scientific equipment</option>
              <option value="MEETING_ROOM">Meeting room</option>
            </select>
          </label>
          <label>Name<input name="name" value={form.name} onChange={updateForm} required maxLength="150" /></label>
          <label>Description<textarea name="description" value={form.description || ''} onChange={updateForm} /></label>
          {user.role === 'SYSTEM_ADMIN' && (
            <label>
              Department ID
              <input
                name="departmentId"
                type="number"
                min="1"
                value={form.departmentId}
                onChange={updateForm}
                required={!editingId}
                disabled={Boolean(editingId)}
              />
            </label>
          )}
          {editingId && user.role === 'LAB_ADMIN' && <p>Department ID: {form.departmentId} (fixed)</p>}
          <label>Location<input name="location" value={form.location || ''} onChange={updateForm} maxLength="200" /></label>
          <label>Capacity<input name="capacity" type="number" min="1" value={form.capacity ?? ''} onChange={updateForm} /></label>
          <label>Opens<input name="openTime" type="time" value={form.openTime} onChange={updateForm} required /></label>
          <label>Closes<input name="closeTime" type="time" value={form.closeTime} onChange={updateForm} required /></label>

          <fieldset>
            <legend>{form.type.replaceAll('_', ' ').toLowerCase()} details</legend>
            {typeFields[form.type].map(([name, label, inputType]) => (
              <label key={name}>
                {label}
                {inputType === 'textarea'
                  ? <textarea name={name} value={form[name] || ''} onChange={updateForm} />
                  : <input
                    name={name}
                    type={inputType || 'text'}
                    min={inputType === 'number' ? '1' : undefined}
                    value={form[name] ?? ''}
                    onChange={updateForm}
                  />}
              </label>
            ))}
          </fieldset>
          <button type="submit" disabled={saving}>{saving ? 'Saving...' : editingId ? 'Save changes' : 'Create resource'}</button>
          {editingId && <button type="button" onClick={cancelEdit}>Cancel edit</button>}
        </form>
      </section>

      <section>
        <h2>Resources</h2>
        {loading && <p role="status">Loading resources...</p>}
        {!loading && resources.length === 0 && <p>No managed resources yet.</p>}
        <ul>
          {resources.map(resource => (
            <li key={resource.id}>
              <h3>{resource.name}</h3>
              <p>{resource.type.replaceAll('_', ' ').toLowerCase()} · Department {resource.departmentId} · {resource.status}</p>
              <button type="button" onClick={() => startEdit(resource.id)}>Edit</button>
              <button type="button" onClick={() => deleteResource(resource)}>Delete</button>
              {resource.status === 'INACTIVE' && (
                <button type="button" onClick={() => changeStatus(resource, 'activate')}>Activate</button>
              )}
              {resource.status !== 'INACTIVE' && resource.status !== 'UNDER_MAINTENANCE' && (
                <button type="button" onClick={() => changeStatus(resource, 'deactivate')}>Deactivate</button>
              )}
              {resource.status === 'AVAILABLE' && (
                <button type="button" onClick={() => changeStatus(resource, 'unavailable')}>Mark unavailable</button>
              )}
              {resource.status === 'UNAVAILABLE' && (
                <button type="button" onClick={() => changeStatus(resource, 'available')}>Mark available</button>
              )}
              <button type="button" onClick={() => showMaintenance(resource)}>
                {maintenanceResource?.id === resource.id ? 'Hide maintenance' : 'Manage maintenance'}
              </button>
            </li>
          ))}
        </ul>
        {maintenanceResource && (
          <section aria-label={`Maintenance for ${maintenanceResource.name}`}>
            <h3>Maintenance: {maintenanceResource.name}</h3>
            <form onSubmit={submitMaintenance}>
              <label>
                Starts
                <input
                  type="datetime-local"
                  value={maintenanceForm.startTime}
                  onChange={event => setMaintenanceForm(current => ({ ...current, startTime: event.target.value }))}
                  required
                />
              </label>
              <label>
                Ends
                <input
                  type="datetime-local"
                  value={maintenanceForm.endTime}
                  onChange={event => setMaintenanceForm(current => ({ ...current, endTime: event.target.value }))}
                  required
                />
              </label>
              <label>
                Reason (optional)
                <textarea
                  value={maintenanceForm.reason}
                  onChange={event => setMaintenanceForm(current => ({ ...current, reason: event.target.value }))}
                />
              </label>
              <button type="submit" disabled={saving}>
                {saving ? 'Scheduling...' : 'Schedule maintenance'}
              </button>
            </form>
            <h4>Scheduled windows</h4>
            {maintenanceLoading && <p role="status">Loading maintenance windows...</p>}
            {!maintenanceLoading && maintenanceWindows.length === 0 && <p>No maintenance windows scheduled.</p>}
            <ul>
              {maintenanceWindows.map(maintenanceWindow => (
                <li key={maintenanceWindow.id}>
                  <p>
                    {maintenanceWindow.startTime.replace('T', ' ')} – {maintenanceWindow.endTime.replace('T', ' ')}
                  </p>
                  {maintenanceWindow.reason && <p>{maintenanceWindow.reason}</p>}
                  <button type="button" onClick={() => deleteMaintenance(maintenanceWindow)}>Delete window</button>
                </li>
              ))}
            </ul>
          </section>
        )}
      </section>
    </main>
  )
}
