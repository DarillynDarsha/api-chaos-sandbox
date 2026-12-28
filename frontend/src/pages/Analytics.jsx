import { useEffect, useMemo, useState } from 'react'
import {
  Activity,
  Clock3,
  CheckCircle2,
  XCircle,
  BarChart3,
  TrendingUp,
} from 'lucide-react'
import {
  AreaChart,
  Area,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
} from 'recharts'
import { getTraffic } from '../services/api'
import './Analytics.css'

const COLORS = ['#18A875', '#D95757', '#D9A64A', '#247F88', '#929B9B']

const getStatus = (item) =>
  Number(item.statusCode ?? item.status ?? item.responseStatus ?? 0)

const getLatency = (item) =>
  Number(item.latencyMs ?? item.latency ?? item.responseTime ?? 0)

const getDate = (item) =>
  new Date(item.createdAt ?? item.timestamp ?? item.requestTime ?? Date.now())

function Analytics() {
  const [traffic, setTraffic] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true

    const loadTraffic = async () => {
      try {
        const response = await getTraffic()
        if (active) {
          setTraffic(Array.isArray(response.data) ? response.data : [])
          setError('')
        }
      } catch {
        if (active) setError('Unable to load analytics data.')
      } finally {
        if (active) setLoading(false)
      }
    }

    loadTraffic()
    const interval = setInterval(loadTraffic, 10000)

    return () => {
      active = false
      clearInterval(interval)
    }
  }, [])

  const analytics = useMemo(() => {
    const total = traffic.length
    const successful = traffic.filter(
      (item) => item.successful === true || item.success === true
    ).length
    const failed = total - successful

    const latencies = traffic.map(getLatency).filter(Number.isFinite)
    const averageLatency = latencies.length
      ? latencies.reduce((sum, value) => sum + value, 0) / latencies.length
      : 0

    const sortedLatencies = [...latencies].sort((a, b) => a - b)

    const volumeMap = {}
    traffic.forEach((item) => {
      const date = getDate(item)
      if (Number.isNaN(date.getTime())) return

      const label = date.toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit',
      })

      if (!volumeMap[label]) {
        volumeMap[label] = { time: label, successful: 0, failed: 0 }
      }

      if (item.successful === true || item.success === true) {
        volumeMap[label].successful += 1
      } else {
        volumeMap[label].failed += 1
      }
    })

    const statusMap = {}
    traffic.forEach((item) => {
      const status = getStatus(item)
      const category = status >= 500
        ? '5xx Server Error'
        : status >= 400
          ? '4xx Client Error'
          : status >= 200
            ? '2xx Success'
            : 'Other'

      statusMap[category] = (statusMap[category] || 0) + 1
    })

    const methodMap = {}
    traffic.forEach((item) => {
      const method = (item.method || 'OTHER').toUpperCase()
      methodMap[method] = (methodMap[method] || 0) + 1
    })

    return {
      total,
      successful,
      failed,
      successRate: total ? (successful / total) * 100 : 0,
      failureRate: total ? (failed / total) * 100 : 0,
      averageLatency,
      fastest: sortedLatencies.length ? sortedLatencies[0] : 0,
      slowest: sortedLatencies.length
        ? sortedLatencies[sortedLatencies.length - 1]
        : 0,
      volume: Object.values(volumeMap).slice(-12),
      statuses: Object.entries(statusMap).map(([name, value]) => ({
        name,
        value,
      })),
      methods: Object.entries(methodMap).map(([name, requests]) => ({
        name,
        requests,
      })),
    }
  }, [traffic])

  const cards = [
    {
      label: 'Total Requests',
      value: analytics.total,
      icon: Activity,
      detail: 'Recorded API requests',
    },
    {
      label: 'Success Rate',
      value: `${analytics.successRate.toFixed(1)}%`,
      icon: CheckCircle2,
      detail: `${analytics.successful} successful requests`,
    },
    {
      label: 'Failure Rate',
      value: `${analytics.failureRate.toFixed(1)}%`,
      icon: XCircle,
      detail: `${analytics.failed} failed requests`,
    },
    {
      label: 'Average Latency',
      value: `${analytics.averageLatency.toFixed(0)} ms`,
      icon: Clock3,
      detail: 'Average response time',
    },
  ]

  if (loading) {
    return <div className="analytics-message">Loading analytics...</div>
  }

  return (
    <section className="analytics-page">
      <div className="analytics-header">
        <div>
          <span className="analytics-eyebrow">PERFORMANCE INSIGHTS</span>
          <h1>Analytics</h1>
          <p>Understand API performance, request patterns and reliability.</p>
        </div>
        <span className="analytics-live">
          <span /> Live · Refreshes every 10s
        </span>
      </div>

      {error && <div className="analytics-error">{error}</div>}

      <div className="analytics-kpi-grid">
        {cards.map(({ label, value, icon: Icon, detail }) => (
          <article className="analytics-kpi" key={label}>
            <div className="analytics-kpi-top">
              <span>{label}</span>
              <Icon size={19} />
            </div>
            <strong>{value}</strong>
            <small>{detail}</small>
          </article>
        ))}
      </div>

      <div className="analytics-chart-grid">
        <article className="analytics-panel analytics-volume">
          <div className="analytics-panel-heading">
            <div>
              <h2>Request Volume Trends</h2>
              <p>Successful and failed requests over time</p>
            </div>
            <TrendingUp size={20} />
          </div>

          <div className="analytics-chart">
            {analytics.volume.length ? (
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={analytics.volume}>
                  <CartesianGrid stroke="#30393A" strokeDasharray="3 3" />
                  <XAxis dataKey="time" stroke="#929B9B" />
                  <YAxis allowDecimals={false} stroke="#929B9B" />
                  <Tooltip contentStyle={{
                    background: '#1C2225',
                    border: '1px solid #30393A',
                    borderRadius: 8,
                  }} />
                  <Area
                    type="monotone"
                    dataKey="successful"
                    stackId="1"
                    stroke="#18A875"
                    strokewidth={2}
                    fill="#18A875"
                    fillOpacity={0.28}
                  />
                  <Area
                    type="monotone"
                    dataKey="failed"
                    stackId="1"
                    stroke="#D95757"
                    strokewidth={2}
                    fill="#D95757"
                    fillOpacity={0.28}
                  />
                </AreaChart>
              </ResponsiveContainer>
            ) : (
              <div className="analytics-empty">No request data available yet.</div>
            )}
          </div>
        </article>

        <article className="analytics-panel">
          <div className="analytics-panel-heading">
            <div>
              <h2>HTTP Status Distribution</h2>
              <p>Breakdown by response category</p>
            </div>
            <BarChart3 size={20} />
          </div>

          <div className="analytics-chart">
            {analytics.statuses.length ? (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={analytics.statuses}
                    dataKey="value"
                    nameKey="name"
                    innerRadius={55}
                    outerRadius={90}
                    paddingAngle={4}
                  >
                    {analytics.statuses.map((entry, index) => (
                      <Cell
                        key={entry.name}
                        fill={COLORS[index % COLORS.length]}
                      />
                    ))}
                  </Pie>
                  <Tooltip contentStyle={{
                    background: '#1C2225',
                    border: '1px solid #30393A',
                    borderRadius: 8,
                  }} />
                </PieChart>
              </ResponsiveContainer>
            ) : (
              <div className="analytics-empty">No status data available yet.</div>
            )}
          </div>

          <div className="analytics-legend">
            {analytics.statuses.map((item, index) => (
              <span key={item.name}>
                <i style={{ background: COLORS[index % COLORS.length] }} />
                {item.name} · {item.value}
              </span>
            ))}
          </div>
        </article>

        <article className="analytics-panel">
          <div className="analytics-panel-heading">
            <div>
              <h2>HTTP Method Distribution</h2>
              <p>Requests grouped by method</p>
            </div>
            <BarChart3 size={20} />
          </div>

          <div className="analytics-chart">
            {analytics.methods.length ? (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={analytics.methods}>
                  <CartesianGrid stroke="#30393A" strokeDasharray="3 3" />
                  <XAxis dataKey="name" stroke="#929B9B" />
                  <YAxis allowDecimals={false} stroke="#929B9B" />
                  <Tooltip contentStyle={{
                    background: '#1C2225',
                    border: '1px solid #30393A',
                    borderRadius: 8,
                  }} />
                  <Bar dataKey="requests" fill="#247F88" radius={[5, 5, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            ) : (
              <div className="analytics-empty">No method data available yet.</div>
            )}
          </div>
        </article>

        <article className="analytics-panel analytics-latency">
          <div className="analytics-panel-heading">
            <div>
              <h2>Response Time Analysis</h2>
              <p>Request latency measurements</p>
            </div>
            <Clock3 size={20} />
          </div>

          <div className="latency-metrics">
            <div>
              <span>Average Response</span>
              <strong>{analytics.averageLatency.toFixed(0)} <small>ms</small></strong>
            </div>
            <div>
              <span>Fastest Request</span>
              <strong>{analytics.fastest.toFixed(0)} <small>ms</small></strong>
            </div>
            <div>
              <span>Slowest Request</span>
              <strong>{analytics.slowest.toFixed(0)} <small>ms</small></strong>
            </div>
          </div>
        </article>
      </div>
    </section>
  )
}

export default Analytics
