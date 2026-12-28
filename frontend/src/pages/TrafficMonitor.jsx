import { useEffect, useMemo, useState, useCallback } from 'react'
import {
  Activity,
  RefreshCw,
  Search,
  CheckCircle2,
  XCircle,
  Clock3,
  ArrowUpRight,
  ChevronDown,
  Radio,
} from 'lucide-react'

import {
  getTraffic,
  getTrafficStreamUrl,
  getAuthToken,
} from '../services/api'

import './TrafficMonitor.css'

function TrafficMonitor() {
  const [traffic, setTraffic] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [isLive, setIsLive] = useState(false)
  const [search, setSearch] = useState('')
  const [methodFilter, setMethodFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState('ALL')

  // Fetch traffic logs
  const fetchTraffic = useCallback(async () => {
    try {
      setError('')

      const response = await getTraffic()

      setTraffic(Array.isArray(response.data) ? response.data : [])
    } catch {
      setError(
        'Unable to load traffic logs. Check your backend connection.',
      )
    } finally {
      setLoading(false)
    }
  }, [])

  // Initial traffic loading
  useEffect(() => {
    let cancelled = false

    const loadTraffic = async () => {
      try {
        const response = await getTraffic()

        if (cancelled) return

        setError('')
        setTraffic(Array.isArray(response.data) ? response.data : [])
      } catch {
        if (!cancelled) {
          setError(
            'Unable to load traffic logs. Check your backend connection.',
          )
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    loadTraffic()

    return () => {
      cancelled = true
    }
  }, [])

  // Authenticated real-time SSE connection
  useEffect(() => {
    const controller = new AbortController()
    let reconnectTimer = null

    const connectStream = async () => {
      while (!controller.signal.aborted) {
        try {
          const token = getAuthToken()

          if (!token) {
            setIsLive(false)
            setError('Authentication required. Please log in again.')
            break
          }

          const response = await fetch(getTrafficStreamUrl(), {
            method: 'GET',
            headers: {
              Accept: 'text/event-stream',
              Authorization: `Bearer ${token}`,
            },
            cache: 'no-store',
            signal: controller.signal,
          })

          if (response.status === 401 || response.status === 403) {
            setIsLive(false)
            setError('Your session has expired. Please log in again.')
            break
          }

          if (!response.ok) {
            throw new Error(
              `Traffic stream failed: ${response.status}`,
            )
          }

          if (!response.body) {
            throw new Error('Streaming response is not supported.')
          }

          setError('')

          const reader = response.body.getReader()
          const decoder = new TextDecoder()

          let buffer = ''

          setIsLive(true)

          while (!controller.signal.aborted) {
            const { value, done } = await reader.read()

            if (done) break

            buffer += decoder.decode(value, { stream: true })
            buffer = buffer.replace(/\r\n/g, '\n')

            const events = buffer.split('\n\n')
            buffer = events.pop() || ''

            for (const eventBlock of events) {
              let eventName = 'message'
              const dataLines = []

              eventBlock.split('\n').forEach((line) => {
                if (line.startsWith('event:')) {
                  eventName = line.slice(6).trim()
                } else if (line.startsWith('data:')) {
                  dataLines.push(line.slice(5).trim())
                }
              })

              if (eventName === 'connected') {
                setIsLive(true)
              }

              if (
                eventName === 'traffic-update' &&
                dataLines.length > 0
              ) {
                try {
                  const data = JSON.parse(dataLines.join('\n'))

                  const newTraffic = {
                    id: data.id,
                    sandbox: {
                      id: data.sandboxId,
                      name: data.sandboxName || 'Unknown',
                    },
                    method: data.method,
                    requestPath: data.path,
                    responseStatus: data.status,
                    latencyMs: data.latencyMs,
                    successful: data.successful,
                    createdAt: data.createdAt,
                  }

                  setTraffic((previousTraffic) => {
                    const alreadyExists = previousTraffic.some(
                      (item) =>
                        String(item.id) === String(newTraffic.id),
                    )

                    if (alreadyExists) {
                      return previousTraffic
                    }

                    return [newTraffic, ...previousTraffic]
                  })
                } catch {
                  setError(
                    'Unable to process incoming traffic event.',
                  )
                }
              }
            }
          }

          await reader.cancel().catch(() => {})
        } catch (err) {
          if (controller.signal.aborted) break

          console.error(
            'Traffic stream connection error:',
            err,
          )
        }

        if (controller.signal.aborted) break

        setIsLive(false)

        await new Promise((resolve) => {
          reconnectTimer = setTimeout(resolve, 3000)
        })
      }
    }

    connectStream()

    return () => {
      controller.abort()

      if (reconnectTimer) {
        clearTimeout(reconnectTimer)
      }

      setIsLive(false)
    }
  }, [])

  // Traffic statistics
  const successfulCount = traffic.filter(
    (item) => item.successful,
  ).length

  const failedCount = traffic.filter(
    (item) => !item.successful,
  ).length

  const averageLatency = traffic.length
    ? Math.round(
        traffic.reduce(
          (total, item) =>
            total + (Number(item.latencyMs) || 0),
          0,
        ) / traffic.length,
      )
    : 0

  // Search and filters
  const filteredTraffic = useMemo(() => {
    return traffic.filter((item) => {
      const matchesSearch = [
        item.requestPath,
        item.method,
        item.sandbox?.name,
        String(item.responseStatus ?? ''),
      ]
        .join(' ')
        .toLowerCase()
        .includes(search.toLowerCase())

      const matchesMethod =
        methodFilter === 'ALL' || item.method === methodFilter

      const matchesStatus =
        statusFilter === 'ALL' ||
        (statusFilter === 'SUCCESS' && item.successful) ||
        (statusFilter === 'FAILED' && !item.successful)

      return (
        matchesSearch &&
        matchesMethod &&
        matchesStatus
      )
    })
  }, [traffic, search, methodFilter, statusFilter])

  // Date formatting - UTC to IST
  const formatDate = (date) => {
    if (!date) return '—'

    let dateValue = String(date)

    // Treat timezone-less backend timestamps as UTC.
    const hasTimezone = /(?:Z|[+-]\d{2}:\d{2})$/i.test(dateValue)

    if (!hasTimezone) {
      dateValue = `${dateValue.replace(' ', 'T')}Z`
    }

    const parsedDate = new Date(dateValue)

    if (Number.isNaN(parsedDate.getTime())) {
      return '—'
    }

    return parsedDate.toLocaleString('en-IN', {
      timeZone: 'Asia/Kolkata',
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: true,
    })
  }

  // Latency formatting
  const formatLatency = (latency) => {
    const value = Number(latency) || 0

    if (value >= 1000) {
      return `${(value / 1000).toFixed(2)} s`
    }

    return `${value} ms`
  }

  return (
    <section className="traffic-monitor">
      <div className="traffic-page-header">
        <div>
          <span className="traffic-eyebrow">
            MONITORING
          </span>

          <h1>Traffic Monitor</h1>

          <p>
            Track API requests, response times and failure activity.
          </p>
        </div>

        <button
          className="traffic-refresh-btn"
          type="button"
          onClick={() => {
            setLoading(true)
            fetchTraffic()
          }}
        >
          <RefreshCw size={16} />
          Refresh
        </button>
      </div>

      <div className="traffic-summary">
        <article className="traffic-summary-card">
          <div className="traffic-summary-icon total">
            <Activity size={20} />
          </div>

          <div>
            <span>Total Requests</span>
            <strong>{traffic.length}</strong>
          </div>
        </article>

        <article className="traffic-summary-card">
          <div className="traffic-summary-icon success">
            <CheckCircle2 size={20} />
          </div>

          <div>
            <span>Successful</span>
            <strong>{successfulCount}</strong>
          </div>
        </article>

        <article className="traffic-summary-card">
          <div className="traffic-summary-icon failed">
            <XCircle size={20} />
          </div>

          <div>
            <span>Failed Requests</span>
            <strong>{failedCount}</strong>
          </div>
        </article>

        <article className="traffic-summary-card">
          <div className="traffic-summary-icon latency">
            <Clock3 size={20} />
          </div>

          <div>
            <span>Average Latency</span>
            <strong>{formatLatency(averageLatency)}</strong>
          </div>
        </article>
      </div>

      <div className="traffic-section">
        <div className="traffic-section-header">
          <div>
            <h2>Request Activity</h2>
            <p>
              Inspect recorded API requests and responses.
            </p>
          </div>

          <span
            className={`traffic-live-indicator ${
              isLive ? 'connected' : 'disconnected'
            }`}
          >
            {isLive ? (
              <Radio size={14} />
            ) : (
              <span />
            )}

            {isLive ? 'Live connection' : 'Reconnecting...'}
          </span>
        </div>

        <div className="traffic-toolbar">
          <div className="traffic-search">
            <Search size={17} />

            <input
              type="text"
              placeholder="Search endpoint, method or sandbox..."
              value={search}
              onChange={(event) =>
                setSearch(event.target.value)
              }
            />
          </div>

          <div className="traffic-filter">
            <select
              value={methodFilter}
              onChange={(event) =>
                setMethodFilter(event.target.value)
              }
            >
              <option value="ALL">All Methods</option>
              <option value="GET">GET</option>
              <option value="POST">POST</option>
              <option value="PUT">PUT</option>
              <option value="PATCH">PATCH</option>
              <option value="DELETE">DELETE</option>
            </select>

            <ChevronDown size={15} />
          </div>

          <div className="traffic-filter">
            <select
              value={statusFilter}
              onChange={(event) =>
                setStatusFilter(event.target.value)
              }
            >
              <option value="ALL">All Status</option>
              <option value="SUCCESS">Successful</option>
              <option value="FAILED">Failed</option>
            </select>

            <ChevronDown size={15} />
          </div>
        </div>

        {error && (
          <div className="traffic-error">
            {error}
          </div>
        )}

        {loading ? (
          <div className="traffic-empty">
            <RefreshCw
              size={22}
              className="traffic-spinner"
            />

            <p>Loading traffic activity...</p>
          </div>
        ) : filteredTraffic.length === 0 ? (
          <div className="traffic-empty">
            <Activity size={32} />

            <h3>No traffic found</h3>

            <p>
              {traffic.length === 0
                ? 'Send an API request through your sandbox to see activity here.'
                : 'Try changing your search or filters.'}
            </p>
          </div>
        ) : (
          <div className="traffic-table-wrapper">
            <table className="traffic-table">
              <thead>
                <tr>
                  <th>METHOD</th>
                  <th>ENDPOINT</th>
                  <th>ENVIRONMENT</th>
                  <th>STATUS</th>
                  <th>LATENCY</th>
                  <th>RESULT</th>
                  <th>TIMESTAMP (IST)</th>
                </tr>
              </thead>

              <tbody>
                {filteredTraffic.map((item) => (
                  <tr key={item.id}>
                    <td>
                      <span
                        className={`traffic-method ${item.method?.toLowerCase()}`}
                      >
                        {item.method}
                      </span>
                    </td>

                    <td>
                      <div className="traffic-endpoint">
                        <code>{item.requestPath}</code>
                        <ArrowUpRight size={13} />
                      </div>
                    </td>

                    <td>
                      <span className="traffic-environment">
                        {item.sandbox?.name || 'Unknown'}
                      </span>
                    </td>

                    <td>
                      <span
                        className={`traffic-http-status ${
                          item.successful ? 'success' : 'failed'
                        }`}
                      >
                        {item.responseStatus ?? 'ERR'}
                      </span>
                    </td>

                    <td className="traffic-latency">
                      {formatLatency(item.latencyMs)}
                    </td>

                    <td>
                      <span
                        className={`traffic-result ${
                          item.successful ? 'success' : 'failed'
                        }`}
                      >
                        {item.successful ? (
                          <CheckCircle2 size={14} />
                        ) : (
                          <XCircle size={14} />
                        )}

                        {item.successful ? 'Success' : 'Failed'}
                      </span>
                    </td>

                    <td className="traffic-timestamp">
                      {formatDate(item.createdAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            <div className="traffic-table-footer">
              Showing {filteredTraffic.length} of {traffic.length} requests
            </div>
          </div>
        )}
      </div>
    </section>
  )
}

export default TrafficMonitor
