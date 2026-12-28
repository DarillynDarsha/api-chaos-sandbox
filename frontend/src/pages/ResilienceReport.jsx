import { useEffect, useState, useCallback } from 'react'
import {
  ShieldCheck,
  ShieldAlert,
  Activity,
  CheckCircle2,
  XCircle,
  Clock3,
  RefreshCw,
  AlertTriangle,
  Zap,
  Server,
} from 'lucide-react'

import {
  getSandboxes,
  getResilienceReport,
} from '../services/api'

import './ResilienceReport.css'

function ResilienceReport() {
  const [sandboxes, setSandboxes] = useState([])
  const [selectedSandbox, setSelectedSandbox] = useState('')
  const [report, setReport] = useState(null)

  const [loadingSandboxes, setLoadingSandboxes] = useState(true)
  const [loadingReport, setLoadingReport] = useState(false)
  const [error, setError] = useState('')

  // Load available sandboxes
  useEffect(() => {
    let cancelled = false

    const loadSandboxes = async () => {
      try {
        const response = await getSandboxes()

        if (cancelled) return

        const data = response.data

        const sandboxList = Array.isArray(data)
          ? data
          : data?.content || data?.sandboxes || []

        setSandboxes(sandboxList)

        if (sandboxList.length > 0) {
          setSelectedSandbox(String(sandboxList[0].id))
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err.response?.data?.message ||
            'Unable to load sandboxes.'
          )
        }
      } finally {
        if (!cancelled) {
          setLoadingSandboxes(false)
        }
      }
    }

    loadSandboxes()

    return () => {
      cancelled = true
    }
  }, [])

  // Fetch resilience report
  const fetchReport = useCallback(async () => {
    if (!selectedSandbox) return

    try {
      setLoadingReport(true)
      setError('')

      const response = await getResilienceReport(selectedSandbox)

      setReport(response.data)
    } catch (err) {
      setReport(null)

      setError(
        err.response?.data?.message ||
        'Unable to load resilience report.'
      )
    } finally {
      setLoadingReport(false)
    }
  }, [selectedSandbox])

  // Automatically fetch report when sandbox changes
  useEffect(() => {
    if (!selectedSandbox) return

    let cancelled = false

    const loadReport = async () => {
      try {
        const response = await getResilienceReport(selectedSandbox)

        if (!cancelled) {
          setReport(response.data)
          setError('')
        }
      } catch (err) {
        if (!cancelled) {
          setReport(null)

          setError(
            err.response?.data?.message ||
            'Unable to load resilience report.'
          )
        }
      } finally {
        if (!cancelled) {
          setLoadingReport(false)
        }
      }
    }

    loadReport()

    return () => {
      cancelled = true
    }
  }, [selectedSandbox])

  const reliability = Number(report?.reliabilityPercentage || 0)

  const statusConfig = {
    HEALTHY: {
      label: 'Healthy',
      icon: ShieldCheck,
      className: 'healthy',
      description: 'API reliability is within a healthy range.',
    },
    DEGRADED: {
      label: 'Degraded',
      icon: ShieldAlert,
      className: 'degraded',
      description: 'API reliability needs attention.',
    },
    UNHEALTHY: {
      label: 'Unhealthy',
      icon: AlertTriangle,
      className: 'unhealthy',
      description: 'API reliability is below the expected threshold.',
    },
  }

  const status = statusConfig[report?.overallStatus] || statusConfig.UNHEALTHY
  const StatusIcon = status.icon

  const metrics = [
    {
      label: 'Total Requests',
      value: report?.totalRequests ?? 0,
      icon: Activity,
      className: 'metric-blue',
    },
    {
      label: 'Successful Requests',
      value: report?.successfulRequests ?? 0,
      icon: CheckCircle2,
      className: 'metric-green',
    },
    {
      label: 'Failed Requests',
      value: report?.failedRequests ?? 0,
      icon: XCircle,
      className: 'metric-red',
    },
    {
      label: 'Average Latency',
      value: `${report?.averageLatencyMs ?? 0} ms`,
      icon: Clock3,
      className: 'metric-orange',
    },
  ]

  if (loadingSandboxes) {
    return (
      <div className="resilience-loading">
        <RefreshCw className="spin" size={24} />
        <p>Loading resilience report...</p>
      </div>
    )
  }

  return (
    <div className="resilience-page">

      {/* PAGE HEADER */}
      <div className="resilience-header">
        <div>
          <div className="resilience-heading">
            <ShieldCheck size={25} />
            <h1>Resilience Report</h1>
          </div>

          <p>
            Evaluate API reliability, failures and chaos engineering results.
          </p>
        </div>

        <div className="resilience-actions">

          <select
            value={selectedSandbox}
            onChange={(e) => {
              setSelectedSandbox(e.target.value)
              setLoadingReport(true)
              setError('')
            }}
            disabled={sandboxes.length === 0}
          >
            {sandboxes.map((sandbox) => (
              <option key={sandbox.id} value={sandbox.id}>
                {sandbox.name || `Sandbox ${sandbox.id}`}
              </option>
            ))}
          </select>

          <button
            className="resilience-refresh"
            onClick={fetchReport}
            disabled={loadingReport || !selectedSandbox}
          >
            <RefreshCw
              size={16}
              className={loadingReport ? 'spin' : ''}
            />
            Refresh
          </button>

        </div>
      </div>

      {/* ERROR */}
      {error && (
        <div className="resilience-error">
          <AlertTriangle size={18} />
          <span>{error}</span>
        </div>
      )}

      {/* NO SANDBOX */}
      {sandboxes.length === 0 && !error && (
        <div className="resilience-empty">
          <Server size={35} />
          <h3>No sandboxes available</h3>
          <p>Create a sandbox to generate a resilience report.</p>
        </div>
      )}

      {/* REPORT CONTENT */}
      {report && (
        <>
          {/* OVERALL STATUS */}
          <div className={`resilience-status-card ${status.className}`}>
            <div className="status-icon">
              <StatusIcon size={30} />
            </div>

            <div className="status-content">
              <span>Overall API Health</span>
              <h2>{status.label}</h2>
              <p>{status.description}</p>
            </div>

            <div className="reliability-score">
              <strong>{reliability.toFixed(2)}%</strong>
              <span>Reliability</span>
            </div>
          </div>

          {/* METRIC CARDS */}
          <div className="resilience-metrics">
            {metrics.map((metric) => {
              const Icon = metric.icon

              return (
                <div className="resilience-metric-card" key={metric.label}>
                  <div className={`metric-icon ${metric.className}`}>
                    <Icon size={21} />
                  </div>

                  <div>
                    <p>{metric.label}</p>
                    <h3>
                      {loadingReport ? '...' : metric.value}
                    </h3>
                  </div>
                </div>
              )
            })}
          </div>

          {/* RELIABILITY SECTION */}
          <div className="resilience-section">
            <div className="section-heading">
              <Activity size={20} />
              <h2>Reliability Overview</h2>
            </div>

            <div className="reliability-details">
              <div className="reliability-detail-header">
                <span>Successful Request Rate</span>
                <strong>{reliability.toFixed(2)}%</strong>
              </div>

              <div className="reliability-progress">
                <div
                  className="reliability-progress-fill"
                  style={{
                    width: `${Math.min(100, Math.max(0, reliability))}%`,
                  }}
                />
              </div>

              <div className="reliability-legend">
                <span>
                  <i className="legend-success" />
                  Successful: {report.successfulRequests}
                </span>

                <span>
                  <i className="legend-failure" />
                  Failed: {report.failedRequests}
                </span>
              </div>
            </div>
          </div>

          {/* CHAOS RESULTS */}
          <div className="resilience-section">
            <div className="section-heading">
              <Zap size={20} />
              <h2>Chaos Engineering Results</h2>
            </div>

            <div className="chaos-results">

              <div className="chaos-result-card">
                <div className="chaos-result-icon timeout-icon">
                  <Clock3 size={22} />
                </div>

                <div>
                  <span>Simulated Timeouts</span>
                  <h3>{report.chaosTimeouts ?? 0}</h3>
                  <small>Timeout events detected</small>
                </div>
              </div>

              <div className="chaos-result-card">
                <div className="chaos-result-icon failure-icon">
                  <AlertTriangle size={22} />
                </div>

                <div>
                  <span>Simulated Failures</span>
                  <h3>{report.chaosFailures ?? 0}</h3>
                  <small>Failure events detected</small>
                </div>
              </div>

            </div>
          </div>
        </>
      )}

      {!report && !error && selectedSandbox && (
        <div className="resilience-empty">
          <Activity size={32} />
          <h3>No report available</h3>
          <p>Generate API traffic to view resilience statistics.</p>
        </div>
      )}

    </div>
  )
}

export default ResilienceReport
