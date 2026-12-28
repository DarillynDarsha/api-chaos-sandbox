import { useEffect, useState } from 'react'
import {
  Plus,
  Search,
  Server,
  Globe,
  Clock3,
  Activity,
  Pencil,
  Trash2,
  Power,
  X,
  RefreshCw,
  Timer,
} from 'lucide-react'

import {
  getSandboxes,
  createSandbox,
  updateSandbox,
  deleteSandbox,
} from '../services/api'

import './SandboxManagement.css'

function SandboxManagement() {
  const [sandboxes, setSandboxes] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [saving, setSaving] = useState(false)

  const emptyForm = {
    name: '',
    targetBaseUrl: '',
    enabled: true,
    latencyMs: '0',
    failureRate: '0',
    timeoutMs: '0',
  }

  const [form, setForm] = useState(emptyForm)

  const fetchSandboxes = async () => {
    try {
      setError('')
      const response = await getSandboxes()
      setSandboxes(response.data)
    } catch {
      setError('Unable to load sandboxes. Check your backend connection.')
    } finally {
      setLoading(false)
    }
  }

  // Initial sandbox loading
  useEffect(() => {
    let cancelled = false

    const loadSandboxes = async () => {
      try {
        const response = await getSandboxes()

        if (cancelled) return

        setError('')
        setSandboxes(response.data)
      } catch {
        if (!cancelled) {
          setError('Unable to load sandboxes. Check your backend connection.')
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    loadSandboxes()

    return () => {
      cancelled = true
    }
  }, [])

  const openCreateForm = () => {
    setEditingId(null)
    setForm({ ...emptyForm })
    setShowForm(true)
  }

  const openEditForm = (sandbox) => {
    setEditingId(sandbox.id)

    setForm({
      name: sandbox.name,
      targetBaseUrl: sandbox.targetBaseUrl,
      enabled: sandbox.enabled,
      latencyMs: String(sandbox.latencyMs ?? 0),
      failureRate: String(sandbox.failureRate ?? 0),
      timeoutMs: String(sandbox.timeoutMs ?? 0),
    })

    setShowForm(true)
  }

  const handleChange = (event) => {
    const { name, value, type, checked } = event.target

    setForm((previous) => ({
      ...previous,
      [name]:
        type === 'checkbox'
          ? checked
          : value,
    }))
  }

  const handleNumericFocus = (event) => {
    const { name, value } = event.target

    if (value === '0') {
      setForm((previous) => ({
        ...previous,
        [name]: '',
      }))
    }
  }

  const handleNumericBlur = (event) => {
    const { name, value } = event.target

    if (value.trim() === '') {
      setForm((previous) => ({
        ...previous,
        [name]: '0',
      }))
    }
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    setSaving(true)
    setError('')

    try {
      const payload = {
        ...form,
        latencyMs: Number(form.latencyMs || 0),
        failureRate: Number(form.failureRate || 0),
        timeoutMs: Number(form.timeoutMs || 0),
      }

      if (editingId) {
        await updateSandbox(editingId, payload)
      } else {
        await createSandbox(payload)
      }

      setShowForm(false)
      setForm({ ...emptyForm })
      setEditingId(null)

      await fetchSandboxes()
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to save sandbox. Please check the details and try again.'
      )
    } finally {
      setSaving(false)
    }
  }

  const handleToggle = async (sandbox) => {
    try {
      await updateSandbox(sandbox.id, {
        ...sandbox,
        enabled: !sandbox.enabled,
      })

      await fetchSandboxes()
    } catch {
      setError('Unable to update sandbox status.')
    }
  }

  const handleDelete = async (sandbox) => {
    const confirmed = window.confirm(
      `Are you sure you want to delete "${sandbox.name}"?`
    )

    if (!confirmed) return

    try {
      await deleteSandbox(sandbox.id)
      await fetchSandboxes()
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to delete sandbox.'
      )
    }
  }

  const filteredSandboxes = sandboxes.filter((sandbox) =>
    `${sandbox.name} ${sandbox.targetBaseUrl}`
      .toLowerCase()
      .includes(search.toLowerCase())
  )

  return (
    <section className="sandbox-management">

      <div className="sandbox-page-header">
        <div>
          <span className="sandbox-eyebrow">ENVIRONMENTS</span>
          <h1>Sandbox Management</h1>
          <p>Configure and manage your API testing environments.</p>
        </div>

        <button className="sandbox-primary-btn" onClick={openCreateForm}>
          <Plus size={17} />
          New Sandbox
        </button>
      </div>

      <div className="sandbox-summary">

        <div className="sandbox-summary-card">
          <Server size={20} />
          <div>
            <span>Total Sandboxes</span>
            <strong>{sandboxes.length}</strong>
          </div>
        </div>

        <div className="sandbox-summary-card">
          <Activity size={20} />
          <div>
            <span>Active</span>
            <strong>{sandboxes.filter((item) => item.enabled).length}</strong>
          </div>
        </div>

        <div className="sandbox-summary-card">
          <Power size={20} />
          <div>
            <span>Inactive</span>
            <strong>{sandboxes.filter((item) => !item.enabled).length}</strong>
          </div>
        </div>

      </div>

      <div className="sandbox-toolbar">

        <div className="sandbox-search">
          <Search size={17} />

          <input
            type="text"
            placeholder="Search sandboxes..."
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </div>

        <button
          className="sandbox-refresh-btn"
          onClick={() => {
            setLoading(true)
            fetchSandboxes()
          }}
          title="Refresh"
        >
          <RefreshCw size={16} />
        </button>

      </div>

      {error && <div className="sandbox-error">{error}</div>}

      {loading ? (

        <div className="sandbox-empty">
          <RefreshCw size={22} className="sandbox-spinner" />
          <p>Loading sandboxes...</p>
        </div>

      ) : filteredSandboxes.length === 0 ? (

        <div className="sandbox-empty">
          <Server size={32} />
          <h3>No sandboxes found</h3>

          <p>
            {search
              ? 'Try a different search term.'
              : 'Create your first sandbox to start testing APIs.'}
          </p>

          {!search && (
            <button className="sandbox-primary-btn" onClick={openCreateForm}>
              <Plus size={17} />
              Create Sandbox
            </button>
          )}
        </div>

      ) : (

        <div className="sandbox-grid">

          {filteredSandboxes.map((sandbox) => (

            <article className="sandbox-card" key={sandbox.id}>

              <div className="sandbox-card-top">

                <div className="sandbox-icon">
                  <Globe size={21} />
                </div>

                <span
                  className={`sandbox-status ${
                    sandbox.enabled ? 'active' : 'inactive'
                  }`}
                >
                  <span />
                  {sandbox.enabled ? 'Active' : 'Inactive'}
                </span>

              </div>

              <h3>{sandbox.name}</h3>

              <a
                className="sandbox-url"
                href={sandbox.targetBaseUrl}
                target="_blank"
                rel="noreferrer"
              >
                {sandbox.targetBaseUrl}
              </a>

              <div className="sandbox-details">

                <div>
                  <Clock3 size={15} />
                  <span>Latency</span>
                  <strong>{sandbox.latencyMs} ms</strong>
                </div>

                <div>
                  <Activity size={15} />
                  <span>Failure rate</span>
                  <strong>{sandbox.failureRate}%</strong>
                </div>

                <div>
                  <Timer size={15} />
                  <span>Timeout</span>
                  <strong>
                    {sandbox.timeoutMs > 0
                      ? `${sandbox.timeoutMs} ms`
                      : 'Disabled'}
                  </strong>
                </div>

              </div>

              <div className="sandbox-card-actions">

                <button
                  className="sandbox-action-btn"
                  onClick={() => openEditForm(sandbox)}
                >
                  <Pencil size={15} />
                  Edit
                </button>

                <button
                  className="sandbox-action-btn"
                  onClick={() => handleToggle(sandbox)}
                >
                  <Power size={15} />
                  {sandbox.enabled ? 'Disable' : 'Enable'}
                </button>

                <button
                  className="sandbox-delete-btn"
                  onClick={() => handleDelete(sandbox)}
                  title="Delete sandbox"
                >
                  <Trash2 size={16} />
                </button>

              </div>

            </article>

          ))}

        </div>

      )}

      {showForm && (

        <div className="sandbox-modal-overlay">

          <div className="sandbox-modal">

            <div className="sandbox-modal-header">

              <div>
                <span className="sandbox-eyebrow">
                  CONFIGURATION
                </span>

                <h2>{editingId ? 'Edit Sandbox' : 'Create Sandbox'}</h2>
              </div>

              <button
                className="sandbox-close-btn"
                onClick={() => setShowForm(false)}
                type="button"
              >
                <X size={20} />
              </button>

            </div>

            <form onSubmit={handleSubmit}>

              <label>
                Sandbox Name

                <input
                  name="name"
                  value={form.name}
                  onChange={handleChange}
                  placeholder="e.g. JSONPlaceholder API"
                  required
                  maxLength={100}
                />
              </label>

              <label>
                Target Base URL

                <input
                  name="targetBaseUrl"
                  type="url"
                  value={form.targetBaseUrl}
                  onChange={handleChange}
                  placeholder="https://api.example.com"
                  required
                />
              </label>

              <div className="sandbox-form-row">

                <label>
                  Latency (ms)

                  <input
                    name="latencyMs"
                    type="number"
                    min="0"
                    max="60000"
                    value={form.latencyMs}
                    onChange={handleChange}
                    onFocus={handleNumericFocus}
                    onBlur={handleNumericBlur}
                    required
                  />
                </label>

                <label>
                  Failure Rate (%)

                  <input
                    name="failureRate"
                    type="number"
                    min="0"
                    max="100"
                    value={form.failureRate}
                    onChange={handleChange}
                    onFocus={handleNumericFocus}
                    onBlur={handleNumericBlur}
                    required
                  />
                </label>

              </div>

              <label>
                Timeout Threshold (ms)

                <input
                  name="timeoutMs"
                  type="number"
                  min="0"
                  max="60000"
                  value={form.timeoutMs}
                  onChange={handleChange}
                  onFocus={handleNumericFocus}
                  onBlur={handleNumericBlur}
                  required
                />

                <small>
                  Set to 0 to disable timeout simulation.
                </small>
              </label>

              <label className="sandbox-enabled-option">

                <input
                  type="checkbox"
                  name="enabled"
                  checked={form.enabled}
                  onChange={handleChange}
                />

                Enable this sandbox

              </label>

              <div className="sandbox-form-actions">

                <button
                  type="button"
                  className="sandbox-cancel-btn"
                  onClick={() => setShowForm(false)}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="sandbox-primary-btn"
                  disabled={saving}
                >
                  {saving
                    ? 'Saving...'
                    : editingId
                      ? 'Save Changes'
                      : 'Create Sandbox'}
                </button>

              </div>

            </form>

          </div>

        </div>

      )}

    </section>
  )
}

export default SandboxManagement
