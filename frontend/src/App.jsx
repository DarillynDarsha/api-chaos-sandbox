import { useEffect, useState, lazy, Suspense } from 'react'

import {
  Activity,
  BarChart3,
  FileCheck2,
  ArrowDownRight,
  ArrowUpRight,
  Bell,
  Box,
  ChevronDown,
  CircleHelp,
  Clock3,
  Code2,
  Command,
  Gauge,
  LayoutDashboard,
  MoreHorizontal,
  Plus,
  Radio,
  Search,
  Settings,
  ShieldAlert,
  ShieldCheck,
  Terminal,
  Zap,
  X,
  AlertTriangle,
  CheckCircle2,
  ArrowRight,
} from 'lucide-react'

import {
  getSandboxes,
  getTraffic,
} from './services/api'

import './App.css'

// LAZY-LOADED PAGES

const SandboxManagement = lazy(() => import('./pages/SandboxManagement'))
const TrafficMonitor = lazy(() => import('./pages/TrafficMonitor'))
const APIConsole = lazy(() => import('./pages/APIConsole'))
const Analytics = lazy(() => import('./pages/Analytics'))
const Contracts = lazy(() => import('./pages/Contracts'))
const ResilienceReport = lazy(() => import('./pages/ResilienceReport'))
const SettingsPage = lazy(() => import('./pages/Settings'))
const DocumentationPage = lazy(() => import('./pages/Documentation'))

// LAZY-LOADED CHART

const TrafficChart = lazy(() => import('./components/TrafficChart'))

const navigation = [
  { label: 'Overview', icon: LayoutDashboard },
  { label: 'Sandboxes', icon: Box },
  { label: 'Traffic Monitor', icon: Activity },
  { label: 'Analytics', icon: BarChart3 },
  { label: 'API Console', icon: Terminal },
  { label: 'Contracts', icon: FileCheck2 },
  { label: 'Resilience Report', icon: ShieldCheck },
]

const preferenceNavigation = [
  { label: 'Settings', icon: Settings },
  { label: 'Documentation', icon: CircleHelp },
]

function formatLatency(value) {
  return `${Math.round(value || 0)} ms`
}

function formatTime(dateString) {
  if (!dateString) return 'Unknown'

  const date = new Date(dateString)
  const seconds = Math.floor((Date.now() - date.getTime()) / 1000)

  if (seconds < 60) return 'Just now'
  if (seconds < 3600) return `${Math.floor(seconds / 60)} min ago`
  if (seconds < 86400) return `${Math.floor(seconds / 3600)} hr ago`

  return date.toLocaleDateString()
}

function buildTrafficChart(logs) {
  const hours = []

  for (let i = 7; i >= 0; i--) {
    const date = new Date()
    date.setMinutes(0, 0, 0)
    date.setHours(date.getHours() - i)

    hours.push({
      hour: date.getHours(),
      dateKey: `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}-${date.getHours()}`,
      time: date.toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit',
        hour12: false,
      }),
      requests: 0,
      failures: 0,
    })
  }

  logs.forEach((log) => {
    const date = new Date(log.createdAt)

    const key = `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}-${date.getHours()}`

    const bucket = hours.find((item) => item.dateKey === key)

    if (bucket) {
      bucket.requests += 1

      if (!log.successful) {
        bucket.failures += 1
      }
    }
  })

  return hours
}

function App({ user, onLogout }) {
  // PROFILE STATE
  const [currentUser, setCurrentUser] = useState(user)



  const [activePage, setActivePage] = useState('Overview')
  const [range, setRange] = useState('Last 8 hours')

  const [sandboxes, setSandboxes] = useState([])
  const [traffic, setTraffic] = useState([])

  const [loading, setLoading] = useState(true)
  const [apiError, setApiError] = useState('')

  // HEADER SEARCH AND NOTIFICATIONS

  const [searchOpen, setSearchOpen] = useState(false)
  const [notificationOpen, setNotificationOpen] = useState(false)
  const [searchQuery, setSearchQuery] = useState('')

  const userInitials = currentUser?.fullName
    ?.trim()
    .split(/\s+/)
    .map((part) => part[0])
    .join('')
    .slice(0, 2)
    .toUpperCase() || 'DD'

  // FETCH DASHBOARD DATA

  useEffect(() => {
    let mounted = true

    const fetchDashboardData = async () => {
      try {
        const [sandboxResponse, trafficResponse] = await Promise.all([
          getSandboxes(),
          getTraffic(),
        ])

        if (!mounted) return

        setSandboxes(
          Array.isArray(sandboxResponse.data)
            ? sandboxResponse.data
            : [],
        )

        setTraffic(
          Array.isArray(trafficResponse.data)
            ? trafficResponse.data
            : [],
        )

        setApiError('')
      } catch (error) {
        if (mounted) {
          setApiError(
            error.response?.data?.message ||
            'Unable to connect to the backend.',
          )
        }
      } finally {
        if (mounted) {
          setLoading(false)
        }
      }
    }

    fetchDashboardData()

    const interval = setInterval(fetchDashboardData, 10000)

    return () => {
      mounted = false
      clearInterval(interval)
    }
  }, [])

  // CLOSE HEADER PANELS WITH ESCAPE

  useEffect(() => {
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setSearchOpen(false)
        setNotificationOpen(false)
        setSearchQuery('')
      }

      if (
        (event.ctrlKey || event.metaKey) &&
        event.key.toLowerCase() === 'k'
      ) {
        event.preventDefault()
        setSearchOpen((previous) => !previous)
        setNotificationOpen(false)
      }
    }

    window.addEventListener('keydown', handleKeyDown)

    return () => {
      window.removeEventListener('keydown', handleKeyDown)
    }
  }, [])

  // HEADER SEARCH

  const searchItems = [
    ...navigation,
    ...preferenceNavigation,
  ].map((item) => ({
    label: item.label,
    description: 'Workspace page',
    icon: item.icon,
    type: 'page',
    destination: item.label,
  }))

  const sandboxSearchItems = sandboxes.map((sandbox) => ({
    label: sandbox.name,
    description: sandbox.targetBaseUrl || 'API sandbox',
    icon: Box,
    type: 'sandbox',
    destination: 'Sandboxes',
  }))

  const trafficSearchItems = traffic.slice(0, 50).map((request) => ({
    label: request.requestPath || 'API request',
    description: `${request.method || 'GET'} · ${request.sandbox?.name || 'Unknown sandbox'} · ${request.responseStatus ?? 'Unknown status'}`,
    icon: Activity,
    type: 'request',
    destination: 'Traffic Monitor',
  }))

  const allSearchItems = [
    ...searchItems,
    ...sandboxSearchItems,
    ...trafficSearchItems,
  ]

  const filteredSearchItems = searchQuery.trim()
    ? allSearchItems
        .filter((item) => (
          `${item.label} ${item.description}`
            .toLowerCase()
            .includes(searchQuery.trim().toLowerCase())
        ))
        .slice(0, 10)
    : searchItems.slice(0, 6)

  const openSearch = () => {
    setSearchOpen(true)
    setNotificationOpen(false)
    setSearchQuery('')
  }

  const openNotifications = () => {
    setNotificationOpen((previous) => !previous)
    setSearchOpen(false)
  }

  const navigateFromSearch = (destination) => {
    setActivePage(destination)
    setSearchOpen(false)
    setSearchQuery('')
  }

  // REAL NOTIFICATIONS FROM TRAFFIC DATA

  const failedNotifications = [...traffic]
    .filter((request) => !request.successful)
    .sort(
      (a, b) =>
        new Date(b.createdAt) - new Date(a.createdAt),
    )
    .slice(0, 10)

  const notificationCount = failedNotifications.length

  // DASHBOARD STATISTICS

  const totalRequests = traffic.length

  const successfulRequests = traffic.filter(
    (item) => item.successful,
  ).length

  const failedRequests = traffic.filter(
    (item) => !item.successful,
  ).length

  const successRate = totalRequests
    ? ((successfulRequests / totalRequests) * 100).toFixed(1)
    : '0.0'

  const averageLatency = totalRequests
    ? Math.round(
        traffic.reduce(
          (total, item) => total + (item.latencyMs || 0),
          0,
        ) / totalRequests,
      )
    : 0

  const activeSandboxes = sandboxes.filter(
    (sandbox) => sandbox.enabled,
  )

  const selectedSandbox = activeSandboxes[0]

  const sandboxRequestCount = selectedSandbox
    ? traffic.filter(
        (item) => item.sandbox?.id === selectedSandbox.id,
      ).length
    : 0

  const chartData = buildTrafficChart(traffic)

  const recentRequests = [...traffic]
    .sort(
      (a, b) =>
        new Date(b.createdAt) - new Date(a.createdAt),
    )
    .slice(0, 5)

  return (
    <div className="app-shell">

      {/* SIDEBAR */}

      <aside className="sidebar">

        <div className="brand">
          <div className="brand-icon">
            <Command size={22} />
          </div>

          <div>
            <h2>chaos<span>lab</span></h2>
            <p>API RESILIENCE PLATFORM</p>
          </div>
        </div>

        <div className="workspace">
          <div className="workspace-avatar">D</div>

          <div className="workspace-info">
            <strong>Development</strong>
            <span>Personal workspace</span>
          </div>

          <ChevronDown size={15} />
        </div>

        <div className="nav-section">

          <span className="nav-heading">WORKSPACE</span>

          {navigation.map(({ label, icon: Icon }) => (
            <button
              key={label}
              className={`nav-item ${activePage === label ? 'active' : ''}`}
              onClick={() => setActivePage(label)}
            >
              <Icon size={18} />
              <span>{label}</span>

              {label === 'Traffic Monitor' && (
                <span className="nav-live-dot" />
              )}
            </button>
          ))}

        </div>

        <div className="nav-section tools-section">

          <span className="nav-heading">PREFERENCES</span>

          {preferenceNavigation.map(({ label, icon: Icon }) => (
            <button
              key={label}
              className={`nav-item ${activePage === label ? 'active' : ''}`}
              onClick={() => setActivePage(label)}
            >
              <Icon size={18} />
              <span>{label}</span>
            </button>
          ))}

        </div>

        <div className="sidebar-bottom">

          <div className="upgrade-card">

            <div className="upgrade-icon">
              <Zap size={17} />
            </div>

            <strong>Build resilient APIs</strong>

            <p>
              Simulate failures. Discover weaknesses.
              Ship with confidence.
            </p>

            <button onClick={() => setActivePage('API Console')}>
              Open API Console <ArrowUpRight size={14} />
            </button>

          </div>

          <div className="profile">

            <div className="profile-avatar">{userInitials}</div>

            <div className="profile-info">
              <strong>{currentUser?.fullName || 'Developer'}</strong>
              <span>{currentUser?.email || 'Free workspace'}</span>
            </div>

            <MoreHorizontal size={19} />

          </div>

        </div>

      </aside>

      {/* MAIN CONTENT */}

      <main className="main-content">

        <header className="topbar">

          <div className="breadcrumb">
            <span>Workspace</span>
            <span className="breadcrumb-divider">/</span>
            <strong>{activePage}</strong>
          </div>

          <div className="topbar-actions">

            <div className="environment-badge">
              <span />
              LOCAL ENVIRONMENT
            </div>

            {/* SEARCH BUTTON */}

            <button
              type="button"
              className={`icon-button ${searchOpen ? 'header-icon-active' : ''}`}
              aria-label="Search"
              title="Search (Ctrl + K)"
              onClick={openSearch}
            >
              <Search size={18} />
            </button>

            {/* NOTIFICATION BUTTON */}

            <button
              type="button"
              className={`icon-button notification-button ${notificationOpen ? 'header-icon-active' : ''}`}
              aria-label="Notifications"
              title="Notifications"
              onClick={openNotifications}
            >
              <Bell size={18} />

              {notificationCount > 0 && (
                <span className="notification-count">
                  {notificationCount > 9 ? '9+' : notificationCount}
                </span>
              )}
            </button>

            {/* SIGN OUT */}

            <button
              type="button"
              className="auth-logout-button"
              onClick={onLogout}
              title="Sign out of your account"
            >
              Sign out
            </button>

          </div>

        </header>

        {/* SEARCH PANEL */}

        {searchOpen && (
          <div className="header-popover-overlay">
            <div className="search-panel">

              <div className="search-panel-input">

                <Search size={19} />

                <input
                  autoFocus
                  type="text"
                  placeholder="Search pages, sandboxes, API requests..."
                  value={searchQuery}
                  onChange={(event) => setSearchQuery(event.target.value)}
                />

                <button
                  type="button"
                  className="popover-close"
                  onClick={() => setSearchOpen(false)}
                  aria-label="Close search"
                >
                  <X size={18} />
                </button>

              </div>

              <div className="search-panel-content">

                <div className="popover-section-heading">
                  {searchQuery.trim() ? 'SEARCH RESULTS' : 'QUICK NAVIGATION'}
                </div>

                {filteredSearchItems.length > 0 ? (

                  <div className="search-results">

                    {filteredSearchItems.map((item, index) => {
                      const Icon = item.icon

                      return (
                        <button
                          type="button"
                          key={`${item.type}-${item.label}-${index}`}
                          className="search-result-item"
                          onClick={() => navigateFromSearch(item.destination)}
                        >

                          <div className="search-result-icon">
                            <Icon size={17} />
                          </div>

                          <div className="search-result-details">
                            <strong>{item.label}</strong>
                            <span>{item.description}</span>
                          </div>

                          <ArrowRight size={15} className="search-result-arrow" />

                        </button>
                      )
                    })}

                  </div>

                ) : (

                  <div className="search-empty">
                    <Search size={23} />
                    <strong>No results found</strong>
                    <span>Try another page name, sandbox or request path.</span>
                  </div>

                )}

              </div>

              <div className="search-panel-footer">
                <span>ESC <small>to close</small></span>
                <span>Search across your workspace</span>
              </div>

            </div>
          </div>
        )}

        {/* NOTIFICATION PANEL */}

        {notificationOpen && (
          <div className="header-popover-overlay notification-overlay">

            <div className="notification-panel">

              <div className="notification-panel-header">

                <div>
                  <h3>Notifications</h3>
                  <p>Recent activity from your API environment</p>
                </div>

                <button
                  type="button"
                  className="popover-close"
                  onClick={() => setNotificationOpen(false)}
                  aria-label="Close notifications"
                >
                  <X size={18} />
                </button>

              </div>

              <div className="notification-panel-content">

                {loading ? (

                  <div className="notification-empty">
                    <Clock3 size={24} />
                    <strong>Loading activity...</strong>
                    <span>Checking your recent API requests.</span>
                  </div>

                ) : failedNotifications.length > 0 ? (

                  failedNotifications.map((request) => (

                    <button
                      type="button"
                      key={request.id}
                      className="notification-item"
                      onClick={() => {
                        setActivePage('Traffic Monitor')
                        setNotificationOpen(false)
                      }}
                    >

                      <div className="notification-icon notification-error">
                        <AlertTriangle size={17} />
                      </div>

                      <div className="notification-details">

                        <strong>API request failed</strong>

                        <span>
                          {request.method} {request.requestPath}
                        </span>

                        <span>
                          {request.sandbox?.name || 'Unknown sandbox'}
                          {' · '}
                          Status {request.responseStatus ?? 'Unknown'}
                        </span>

                        <small>{formatTime(request.createdAt)}</small>

                      </div>

                      <ArrowRight size={15} className="notification-arrow" />

                    </button>

                  ))

                ) : (

                  <div className="notification-empty">

                    <CheckCircle2 size={26} />

                    <strong>You're all caught up</strong>

                    <span>
                      No failed API requests found in the available activity.
                    </span>

                  </div>

                )}

              </div>

              <div className="notification-panel-footer">

                <button
                  type="button"
                  onClick={() => {
                    setActivePage('Traffic Monitor')
                    setNotificationOpen(false)
                  }}
                >
                  View Traffic Monitor <ArrowRight size={14} />
                </button>

              </div>

            </div>

          </div>
        )}

        {/* PAGE ROUTING */}

        <Suspense
          fallback={
            <div className="dashboard">
              <div className="page-heading">
                <div>
                  <div className="eyebrow">
                    <span className="eyebrow-line" />
                    WORKSPACE
                  </div>

                  <h1>Loading...</h1>

                  <p>Please wait while the page loads.</p>
                </div>
              </div>
            </div>
          }
        >

          {activePage === 'Sandboxes' ? (

            <div className="dashboard">
              <SandboxManagement />
            </div>

          ) : activePage === 'Traffic Monitor' ? (

            <div className="dashboard">
              <TrafficMonitor />
            </div>

          ) : activePage === 'Analytics' ? (

            <div className="dashboard">
              <Analytics />
            </div>

          ) : activePage === 'API Console' ? (

            <div className="dashboard">
              <APIConsole />
            </div>

          ) : activePage === 'Contracts' ? (

            <div className="dashboard">
              <Contracts />
            </div>

          ) : activePage === 'Resilience Report' ? (

            <div className="dashboard">
              <ResilienceReport />
            </div>

          ) : activePage === 'Settings' ? (

            <div className="dashboard">
              <SettingsPage
                user={currentUser}
                onLogout={onLogout}
                onProfileUpdated={setCurrentUser}
              />
            </div>

          ) : activePage === 'Documentation' ? (

            <div className="dashboard">
              <DocumentationPage />
            </div>

          ) : activePage === 'Overview' ? (

            <div className="dashboard">

              {/* PAGE HEADING */}

              <section className="page-heading">

                <div>

                  <div className="eyebrow">
                    <span className="eyebrow-line" />
                    SYSTEM OVERVIEW
                  </div>

                  <h1>Dashboard</h1>

                  <p>
                    Monitor your API performance and test resilience in real time.
                  </p>

                </div>

                <button
                  className="primary-button"
                  onClick={() => setActivePage('Sandboxes')}
                >
                  <Plus size={17} />
                  New Sandbox
                </button>

              </section>

              {/* CONNECTION STATUS */}

              <section className="system-status">

                <div className="status-left">

                  <div className="status-icon">
                    {apiError
                      ? <ShieldAlert size={19} />
                      : <ShieldCheck size={19} />
                    }
                  </div>

                  <div>
                    <strong>
                      {loading
                        ? 'Connecting to backend...'
                        : apiError
                          ? 'Backend connection issue'
                          : 'All systems operational'
                      }
                    </strong>

                    <span>
                      {apiError || (
                        loading
                          ? 'Fetching your sandbox data.'
                          : 'Your API sandbox environment is ready.'
                      )}
                    </span>
                  </div>

                </div>

                <div className="status-right">
                  <span className="status-dot" />

                  {apiError ? 'CONNECTION ERROR' : 'SYSTEM HEALTHY'}
                </div>

              </section>

              {/* STATISTICS */}

              <section className="stats-grid">

                <StatCard
                  label="Total Requests"
                  value={totalRequests.toLocaleString()}
                  change={`${totalRequests} records`}
                  positive
                  icon={Activity}
                  iconClass="stat-green"
                  description="Recorded API requests"
                />

                <StatCard
                  label="Success Rate"
                  value={`${successRate}%`}
                  change={`${successfulRequests} successful`}
                  positive
                  icon={ShieldCheck}
                  iconClass="stat-sage"
                  description="Successful API requests"
                />

                <StatCard
                  label="Failed Requests"
                  value={failedRequests.toLocaleString()}
                  change={`${failedRequests} failures`}
                  positive={failedRequests === 0}
                  icon={ShieldAlert}
                  iconClass="stat-red"
                  description="Failed API requests"
                />

                <StatCard
                  label="Avg. Latency"
                  value={formatLatency(averageLatency)}
                  change="Database average"
                  positive
                  icon={Gauge}
                  iconClass="stat-amber"
                  description="Average response time"
                />

              </section>

              {/* CHART AND SANDBOX */}

              <section className="content-grid">

                <div className="panel traffic-panel">

                  <div className="panel-header">

                    <div>
                      <h3>Request Traffic</h3>
                      <p>API requests over the last 8 hours</p>
                    </div>

                    <select
                      value={range}
                      onChange={(e) => setRange(e.target.value)}
                      className="range-select"
                    >
                      <option>Last 8 hours</option>
                      <option>Last 24 hours</option>
                      <option>Last 7 days</option>
                    </select>

                  </div>

                  <div className="chart-legend">
                    <span>
                      <i className="legend-success" />
                      Successful requests
                    </span>

                    <span>
                      <i className="legend-failure" />
                      Failed requests
                    </span>
                  </div>

                  <div className="chart-container">
                    <TrafficChart data={chartData} />
                  </div>

                </div>

                {/* ACTIVE SANDBOX */}

                <div className="panel sandbox-panel">

                  <div className="panel-header">

                    <div>
                      <h3>Active Sandboxes</h3>
                      <p>Your configured API environments</p>
                    </div>

                    <button
                      className="text-button"
                      onClick={() => setActivePage('Sandboxes')}
                    >
                      View all <ArrowUpRight size={14} />
                    </button>

                  </div>

                  {selectedSandbox ? (

                    <>

                      <div className="sandbox-item">

                        <div className="sandbox-symbol">
                          <Code2 size={19} />
                        </div>

                        <div className="sandbox-details">
                          <strong>{selectedSandbox.name}</strong>

                          <span>
                            {selectedSandbox.targetBaseUrl}
                          </span>
                        </div>

                        <span className="sandbox-active">
                          <i /> Active
                        </span>

                      </div>

                      <div className="sandbox-metrics">

                        <div>
                          <span>Latency</span>
                          <strong>{selectedSandbox.latencyMs} ms</strong>
                        </div>

                        <div>
                          <span>Failure rate</span>
                          <strong>{selectedSandbox.failureRate}%</strong>
                        </div>

                        <div>
                          <span>Requests</span>
                          <strong>{sandboxRequestCount}</strong>
                        </div>

                      </div>

                      <div className="sandbox-footer">

                        <span>
                          <Radio size={14} /> Proxy endpoint
                        </span>

                        <span className="proxy-status">
                          CONNECTED
                        </span>

                      </div>

                    </>

                  ) : (

                    <div className="sandbox-empty">
                      <Box size={25} />
                      <strong>No active sandboxes</strong>
                      <span>Create a sandbox to start testing APIs.</span>
                    </div>

                  )}

                  <div className="sandbox-count">
                    {activeSandboxes.length} active / {sandboxes.length} total
                  </div>

                </div>

              </section>

              {/* RECENT REQUESTS */}

              <section className="panel requests-panel">

                <div className="panel-header">

                  <div>
                    <h3>Recent Requests</h3>
                    <p>Latest API activity across your sandboxes</p>
                  </div>

                  <button
                    className="text-button"
                    onClick={() => setActivePage('Traffic Monitor')}
                  >
                    View traffic <ArrowUpRight size={14} />
                  </button>

                </div>

                <div className="table-wrapper">

                  <table>

                    <thead>
                      <tr>
                        <th>METHOD</th>
                        <th>REQUEST PATH</th>
                        <th>SANDBOX</th>
                        <th>STATUS</th>
                        <th>LATENCY</th>
                        <th>TIME</th>
                      </tr>
                    </thead>

                    <tbody>

                      {recentRequests.length > 0 ? (

                        recentRequests.map((request) => (

                          <tr key={request.id}>

                            <td>
                              <span
                                className={`method-badge method-${request.method.toLowerCase()}`}
                              >
                                {request.method}
                              </span>
                            </td>

                            <td className="request-path">
                              {request.requestPath}
                            </td>

                            <td className="sandbox-name">
                              {request.sandbox?.name || 'Unknown'}
                            </td>

                            <td>
                              <span
                                className={`http-status ${
                                  request.successful
                                    ? 'http-success'
                                    : 'http-error'
                                }`}
                              >
                                <i />
                                {request.responseStatus}
                              </span>
                            </td>

                            <td className="latency-value">
                              {formatLatency(request.latencyMs)}
                            </td>

                            <td className="time-value">
                              {formatTime(request.createdAt)}
                            </td>

                          </tr>

                        ))

                      ) : (

                        <tr>
                          <td colSpan="6" className="empty-table">
                            {loading
                              ? 'Loading requests...'
                              : 'No API requests recorded yet.'
                            }
                          </td>
                        </tr>

                      )}

                    </tbody>

                  </table>

                </div>

                <div className="table-footer">

                  <span>
                    Showing {recentRequests.length} of {totalRequests} requests
                  </span>

                  <button onClick={() => setActivePage('Traffic Monitor')}>
                    Explore all requests →
                  </button>

                </div>

              </section>

              {/* FOOTER */}

              <footer className="dashboard-footer">

                <span>
                  © 2026 ChaosLab · API Contract & Chaos Sandbox
                </span>

                <span>
                  <Clock3 size={13} /> Auto-refresh every 10 seconds
                </span>

              </footer>

            </div>

          ) : (

            <div className="dashboard">

              <section className="page-heading">

                <div>

                  <div className="eyebrow">
                    <span className="eyebrow-line" />
                    WORKSPACE
                  </div>

                  <h1>{activePage}</h1>

                  <p>This section is coming soon.</p>

                </div>

              </section>

            </div>

          )}

        </Suspense>

      </main>

    </div>
  )
}

function StatCard({
  label,
  value,
  change,
  positive,
  icon: Icon,
  iconClass,
  description,
}) {
  return (

    <div className="stat-card">

      <div className="stat-top">
        <span>{label}</span>

        <div className={`stat-icon ${iconClass}`}>
          <Icon size={18} />
        </div>
      </div>

      <div className="stat-value">{value}</div>

      <div className="stat-bottom">

        <span className={`stat-change ${positive ? 'positive' : 'negative'}`}>

          {positive
            ? <ArrowUpRight size={14} />
            : <ArrowDownRight size={14} />
          }

          {change}

        </span>

        <span>{description}</span>

      </div>

    </div>

  )
}

export default App
