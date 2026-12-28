import { useCallback, useEffect, useState } from 'react'

import {
  FileCheck2,
  Plus,
  Search,
  RefreshCw,
  Play,
  Pencil,
  Trash2,
  CheckCircle2,
  XCircle,
  X,
  LoaderCircle,
  ChevronDown,
  ShieldCheck,
  AlertTriangle,
  Code2,
} from 'lucide-react'

import {
  getSandboxes,
  getContracts,
  createContract,
  updateContract,
  updateContractStatus,
  deleteContract,
  validateContract,
  validateAllContracts,
  getRegressionHistory,
  getRegressionRunDetails,
} from '../services/api'

import './Contracts.css'

const DEFAULT_SCHEMA = JSON.stringify(
  {
    type: 'object',
    required: ['userId', 'id', 'title', 'body'],
    properties: {
      userId: { type: 'integer' },
      id: { type: 'integer' },
      title: { type: 'string' },
      body: { type: 'string' },
    },
  },
  null,
  2
)

const EMPTY_FORM = {
  name: '',
  method: 'GET',
  endpointPath: '/posts/1',
  expectedStatus: 200,
  schemaJson: DEFAULT_SCHEMA,
  enabled: true,
}

function getErrorMessage(error) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.error ||
    error?.message ||
    'Something went wrong. Please try again.'
  )
}

export default function Contracts() {
  const [sandboxes, setSandboxes] = useState([])
  const [selectedSandbox, setSelectedSandbox] = useState('')
  const [contracts, setContracts] = useState([])

  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [runningId, setRunningId] = useState(null)
  const [runningAll, setRunningAll] = useState(false)

  const [showModal, setShowModal] = useState(false)
  const [editingContract, setEditingContract] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)

  const [searchTerm, setSearchTerm] = useState('')
  const [filter, setFilter] = useState('All')

  const [validationResults, setValidationResults] = useState({})
  const [regressionSummary, setRegressionSummary] = useState(null)

  const [regressionHistory, setRegressionHistory] = useState([])
  const [historyLoading, setHistoryLoading] = useState(false)
  const [selectedHistoryRun, setSelectedHistoryRun] = useState(null)
  const [historyDetailLoading, setHistoryDetailLoading] = useState(false)

  const [pageError, setPageError] = useState('')
  const [modalError, setModalError] = useState('')

  // LOAD REGRESSION HISTORY
  const loadRegressionHistory = useCallback(
    async (sandboxId = selectedSandbox) => {
      if (!sandboxId) return

      try {
        setHistoryLoading(true)

        const response = await getRegressionHistory(sandboxId)

        setRegressionHistory(response.data || [])
      } catch (error) {
        setPageError(getErrorMessage(error))
      } finally {
        setHistoryLoading(false)
      }
    },
    [selectedSandbox]
  )

  // LOAD CONTRACTS
  const loadContracts = useCallback(
    async (sandboxId = selectedSandbox) => {
      if (!sandboxId) return

      try {
        setLoading(true)
        setPageError('')

        const response = await getContracts(sandboxId)

        setContracts(response.data || [])
      } catch (error) {
        setPageError(getErrorMessage(error))
      } finally {
        setLoading(false)
      }
    },
    [selectedSandbox]
  )

  // INITIAL SANDBOX LOADING
  useEffect(() => {
    let isActive = true

    const initializeSandboxes = async () => {
      try {
        const response = await getSandboxes()
        const data = response.data || []

        if (!isActive) return

        setSandboxes(data)

        if (data.length > 0) {
          setSelectedSandbox(String(data[0].id))
        } else {
          setContracts([])
          setRegressionHistory([])
          setLoading(false)
        }
      } catch (error) {
        if (isActive) {
          setPageError(getErrorMessage(error))
          setLoading(false)
        }
      }
    }

    initializeSandboxes()

    return () => {
      isActive = false
    }
  }, [])

  // LOAD CONTRACTS AND HISTORY WHEN SANDBOX CHANGES
  useEffect(() => {
    if (!selectedSandbox) return

    let isActive = true

    const fetchSandboxData = async () => {
      try {
        const [contractsResponse, historyResponse] = await Promise.all([
          getContracts(selectedSandbox),
          getRegressionHistory(selectedSandbox),
        ])

        if (!isActive) return

        setContracts(contractsResponse.data || [])
        setRegressionHistory(historyResponse.data || [])
        setPageError('')
      } catch (error) {
        if (isActive) {
          setPageError(getErrorMessage(error))
        }
      } finally {
        if (isActive) {
          setLoading(false)
          setHistoryLoading(false)
        }
      }
    }

    fetchSandboxData()

    return () => {
      isActive = false
    }
  }, [selectedSandbox])

  // VIEW HISTORICAL REGRESSION RUN
  const handleViewHistoryRun = async (runId) => {
    if (!selectedSandbox || !runId) return

    try {
      setHistoryDetailLoading(true)

      const response = await getRegressionRunDetails(
        selectedSandbox,
        runId
      )

      setSelectedHistoryRun(response.data)
    } catch (error) {
      setPageError(getErrorMessage(error))
    } finally {
      setHistoryDetailLoading(false)
    }
  }

  // CREATE CONTRACT MODAL
  const openCreateModal = () => {
    setEditingContract(null)
    setForm({ ...EMPTY_FORM })
    setModalError('')
    setShowModal(true)
  }

  // EDIT CONTRACT MODAL
  const openEditModal = (contract) => {
    setEditingContract(contract)

    setForm({
      name: contract.name || '',
      method: contract.method || 'GET',
      endpointPath: contract.endpointPath || '/',
      expectedStatus: contract.expectedStatus || 200,
      schemaJson: contract.schemaJson || DEFAULT_SCHEMA,
      enabled: contract.enabled ?? true,
    })

    setModalError('')
    setShowModal(true)
  }

  // CLOSE MODAL
  const closeModal = () => {
    if (saving) return

    setShowModal(false)
    setEditingContract(null)
    setModalError('')
  }

  // FORM INPUT HANDLING
  const handleFormChange = (event) => {
    const { name, value, type, checked } = event.target

    setForm((previous) => ({
      ...previous,
      [name]: type === 'checkbox' ? checked : value,
    }))
  }

  // CREATE / UPDATE CONTRACT
  const handleSave = async (event) => {
    event.preventDefault()

    try {
      setSaving(true)
      setModalError('')

      JSON.parse(form.schemaJson)

      const payload = {
        name: form.name.trim(),
        method: form.method,
        endpointPath: form.endpointPath.trim(),
        expectedStatus: Number(form.expectedStatus),
        schemaJson: form.schemaJson,
        enabled: form.enabled,
      }

      if (editingContract) {
        await updateContract(
          selectedSandbox,
          editingContract.id,
          payload
        )
      } else {
        await createContract(selectedSandbox, payload)
      }

      setShowModal(false)
      setEditingContract(null)
      setValidationResults({})
      setRegressionSummary(null)

      await loadContracts()
    } catch (error) {
      if (error instanceof SyntaxError) {
        setModalError('Invalid JSON schema. Please check the JSON format.')
      } else {
        setModalError(getErrorMessage(error))
      }
    } finally {
      setSaving(false)
    }
  }

  // DELETE CONTRACT
  const handleDelete = async (contract) => {
    const confirmed = window.confirm(
      `Delete "${contract.name}" contract? This action cannot be undone.`
    )

    if (!confirmed) return

    try {
      await deleteContract(selectedSandbox, contract.id)

      setValidationResults((previous) => {
        const updated = { ...previous }

        delete updated[contract.id]

        return updated
      })

      setRegressionSummary(null)

      await loadContracts()
    } catch (error) {
      setPageError(getErrorMessage(error))
    }
  }

  // ENABLE / DISABLE CONTRACT
  const handleToggle = async (contract) => {
    try {
      await updateContractStatus(
        selectedSandbox,
        contract.id,
        !contract.enabled
      )

      setValidationResults((previous) => {
        const updated = { ...previous }

        delete updated[contract.id]

        return updated
      })

      setRegressionSummary(null)

      await loadContracts()
    } catch (error) {
      setPageError(getErrorMessage(error))
    }
  }

  // INDIVIDUAL CONTRACT VALIDATION
  const handleValidate = async (contract) => {
    if (runningAll || runningId !== null) return

    try {
      setRunningId(contract.id)
      setPageError('')
      setRegressionSummary(null)

      const response = await validateContract(
        selectedSandbox,
        contract.id
      )

      setValidationResults((previous) => ({
        ...previous,
        [contract.id]: response.data,
      }))

      await loadContracts()
    } catch (error) {
      setPageError(getErrorMessage(error))
    } finally {
      setRunningId(null)
    }
  }

  // RUN ALL ENABLED CONTRACTS
  const handleRunAll = async () => {
    const currentEnabledCount = contracts.filter(
      (contract) => contract.enabled
    ).length

    if (
      !selectedSandbox ||
      runningAll ||
      runningId !== null ||
      currentEnabledCount === 0
    ) {
      return
    }

    try {
      setRunningAll(true)
      setPageError('')
      setRegressionSummary(null)
      setValidationResults({})

      const response = await validateAllContracts(selectedSandbox)
      const summary = response.data

      setRegressionSummary(summary)

      await loadRegressionHistory(selectedSandbox)

      const updatedResults = {}

      summary.results?.forEach((result) => {
        updatedResults[result.contractId] = result
      })

      setValidationResults(updatedResults)
    } catch (error) {
      setPageError(getErrorMessage(error))
    } finally {
      setRunningAll(false)
    }
  }

  // FILTER CONTRACTS
  const filteredContracts = contracts.filter((contract) => {
    const matchesSearch =
      contract.name?.toLowerCase().includes(searchTerm.toLowerCase()) ||
      contract.endpointPath?.toLowerCase().includes(searchTerm.toLowerCase())

    const matchesFilter =
      filter === 'All' ||
      (filter === 'Enabled' && contract.enabled) ||
      (filter === 'Disabled' && !contract.enabled)

    return matchesSearch && matchesFilter
  })

  const enabledCount = contracts.filter(
    (item) => item.enabled
  ).length

  const passCount = Object.values(validationResults).filter(
    (result) => result.passed === true
  ).length

  const failCount = Object.values(validationResults).filter(
    (result) => result.passed === false
  ).length

  return (
    <div className="contracts-page">

      <div className="contracts-header">
        <div>
          <div className="contracts-eyebrow">
            <FileCheck2 size={15} />
            API RELIABILITY
          </div>

          <h1>API Contracts</h1>

          <p>
            Define expected API responses and validate endpoint behaviour
            against your contracts.
          </p>
        </div>

        <button
          className="contracts-primary-btn"
          onClick={openCreateModal}
          disabled={!selectedSandbox || runningAll}
        >
          <Plus size={17} />
          New Contract
        </button>
      </div>

      {pageError && (
        <div className="contracts-error-banner">
          <AlertTriangle size={17} />

          <span>{pageError}</span>

          <button onClick={() => setPageError('')}>
            <X size={16} />
          </button>
        </div>
      )}

      <div className="contracts-toolbar">

        <div className="contracts-sandbox-select">
          <label>ACTIVE SANDBOX</label>

          <div className="contracts-select-wrap">
            <select
              value={selectedSandbox}
              onChange={(event) => {
                setSelectedSandbox(event.target.value)
                setValidationResults({})
                setRegressionSummary(null)
                setSelectedHistoryRun(null)
                setLoading(true)
                setHistoryLoading(true)
              }}
              disabled={runningAll}
            >
              {sandboxes.map((sandbox) => (
                <option key={sandbox.id} value={sandbox.id}>
                  {sandbox.name}
                </option>
              ))}
            </select>

            <ChevronDown size={16} />
          </div>
        </div>

        <div className="contracts-toolbar-actions">

          <button
            className="contracts-run-all-btn"
            onClick={handleRunAll}
            disabled={
              loading ||
              runningAll ||
              runningId !== null ||
              !selectedSandbox ||
              enabledCount === 0
            }
          >
            {runningAll ? (
              <LoaderCircle className="contracts-spinner" size={15} />
            ) : (
              <Play size={15} />
            )}

            {runningAll ? 'Running Tests...' : 'Run All Contracts'}
          </button>

          <button
            className="contracts-refresh-btn"
            onClick={() => loadContracts()}
            disabled={loading || runningAll || !selectedSandbox}
          >
            <RefreshCw size={15} />
            Refresh
          </button>

        </div>
      </div>

      <div className="contracts-stats">

        <div className="contracts-stat-card">
          <div className="contracts-stat-icon">
            <FileCheck2 size={19} />
          </div>

          <div>
            <span>Total Contracts</span>
            <strong>{contracts.length}</strong>
          </div>
        </div>

        <div className="contracts-stat-card">
          <div className="contracts-stat-icon success">
            <ShieldCheck size={19} />
          </div>

          <div>
            <span>Enabled</span>
            <strong>{enabledCount}</strong>
          </div>
        </div>

        <div className="contracts-stat-card">
          <div className="contracts-stat-icon success">
            <CheckCircle2 size={19} />
          </div>

          <div>
            <span>Validation Passed</span>
            <strong>{passCount}</strong>
          </div>
        </div>

        <div className="contracts-stat-card">
          <div className="contracts-stat-icon danger">
            <XCircle size={19} />
          </div>

          <div>
            <span>Validation Failed</span>
            <strong>{failCount}</strong>
          </div>
        </div>

      </div>

      {/* REGRESSION TEST SUMMARY */}
      {regressionSummary && (
        <div className="regression-summary">

          <div className="regression-summary-header">
            <div>
              <span className="regression-eyebrow">
                <ShieldCheck size={15} />
                REGRESSION TEST REPORT
              </span>

              <h2>Test Execution Summary</h2>

              <p>
                Results from the latest execution of all enabled contracts.
              </p>
            </div>

            <span
              className={`regression-result-badge ${
                regressionSummary.overallResult === 'PASS'
                  ? 'passed'
                  : regressionSummary.overallResult === 'FAIL'
                    ? 'failed'
                    : 'empty'
              }`}
            >
              {regressionSummary.overallResult}
            </span>
          </div>

          <div className="regression-metrics">

            <div>
              <span>Total Executed</span>
              <strong>{regressionSummary.totalContracts}</strong>
            </div>

            <div>
              <span>Passed</span>
              <strong className="regression-pass">
                {regressionSummary.passedContracts}
              </strong>
            </div>

            <div>
              <span>Failed</span>
              <strong className="regression-fail">
                {regressionSummary.failedContracts}
              </strong>
            </div>

            <div>
              <span>Pass Percentage</span>
              <strong>{regressionSummary.passPercentage}%</strong>
            </div>

          </div>

          <div className="regression-progress-track">
            <div
              className="regression-progress-fill"
              style={{
                width: `${regressionSummary.passPercentage}%`,
              }}
            />
          </div>

          <div className="regression-progress-label">
            <span>Overall contract success rate</span>
            <strong>{regressionSummary.passPercentage}%</strong>
          </div>

        </div>
      )}

      {/* REGRESSION HISTORY */}
      <section className="regression-history">

        <div className="regression-history-header">
          <div>
            <span className="regression-eyebrow">
              <RefreshCw size={14} />
              EXECUTION RECORDS
            </span>

            <h2>Regression History</h2>

            <p>
              Review previous contract test runs and their saved results.
            </p>
          </div>

          <button
            className="contracts-refresh-btn"
            onClick={() => loadRegressionHistory()}
            disabled={historyLoading || !selectedSandbox}
          >
            {historyLoading ? (
              <LoaderCircle className="contracts-spinner" size={14} />
            ) : (
              <RefreshCw size={14} />
            )}

            Refresh History
          </button>
        </div>

        {historyLoading ? (
          <div className="history-empty">
            <LoaderCircle className="contracts-spinner" size={22} />
            <span>Loading regression history...</span>
          </div>
        ) : regressionHistory.length === 0 ? (
          <div className="history-empty">
            <FileCheck2 size={25} />

            <strong>No regression runs yet</strong>

            <span>
              Run all enabled contracts to create your first history record.
            </span>
          </div>
        ) : (
          <div className="history-table-wrap">

            <table className="history-table">
              <thead>
                <tr>
                  <th>RUN</th>
                  <th>EXECUTED AT</th>
                  <th>CONTRACTS</th>
                  <th>PASS RATE</th>
                  <th>RESULT</th>
                  <th></th>
                </tr>
              </thead>

              <tbody>
                {regressionHistory.map((run) => (
                  <tr key={run.id}>
                    <td>#{run.id}</td>

                    <td>
                      {run.executedAt
                        ? new Date(run.executedAt).toLocaleString()
                        : '—'}
                    </td>

                    <td>
                      <span className="history-pass-count">
                        {run.passedContracts} passed
                      </span>

                      <span className="history-fail-count">
                        {run.failedContracts} failed
                      </span>
                    </td>

                    <td>
                      {Number(run.passPercentage || 0).toFixed(1)}%
                    </td>

                    <td>
                      <span
                        className={`history-result-badge ${
                          run.overallResult === 'PASS'
                            ? 'passed'
                            : run.overallResult === 'FAIL'
                              ? 'failed'
                              : 'empty'
                        }`}
                      >
                        {run.overallResult}
                      </span>
                    </td>

                    <td>
                      <button
                        className="history-view-btn"
                        onClick={() => handleViewHistoryRun(run.id)}
                        disabled={historyDetailLoading}
                      >
                        View Details
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

          </div>
        )}

        {historyDetailLoading && (
          <div className="history-detail-loading">
            <LoaderCircle className="contracts-spinner" size={17} />
            Loading saved report...
          </div>
        )}

        {selectedHistoryRun && (
          <div className="history-detail">

            <div className="history-detail-header">
              <div>
                <span className="regression-eyebrow">
                  SAVED EXECUTION · RUN #{selectedHistoryRun.id}
                </span>

                <h3>Historical Test Report</h3>

                <p>
                  {selectedHistoryRun.executedAt
                    ? new Date(selectedHistoryRun.executedAt).toLocaleString()
                    : 'Execution date unavailable'}
                </p>
              </div>

              <button
                className="contract-icon-btn"
                onClick={() => setSelectedHistoryRun(null)}
                title="Close report"
              >
                <X size={17} />
              </button>
            </div>

            <div className="history-detail-metrics">

              <div>
                <span>Total</span>
                <strong>{selectedHistoryRun.totalContracts}</strong>
              </div>

              <div>
                <span>Passed</span>
                <strong className="regression-pass">
                  {selectedHistoryRun.passedContracts}
                </strong>
              </div>

              <div>
                <span>Failed</span>
                <strong className="regression-fail">
                  {selectedHistoryRun.failedContracts}
                </strong>
              </div>

              <div>
                <span>Pass rate</span>
                <strong>
                  {Number(selectedHistoryRun.passPercentage || 0).toFixed(1)}%
                </strong>
              </div>

            </div>

            <div className="history-result-list">

              {(selectedHistoryRun.results || []).map((result) => (
                <article
                  className={`history-result-card ${
                    result.passed ? 'passed' : 'failed'
                  }`}
                  key={result.id}
                >

                  <div className="history-result-top">
                    <div>
                      <strong>{result.contractName}</strong>
                      <span>CONTRACT #{result.contractId}</span>
                    </div>

                    <span
                      className={`history-result-badge ${
                        result.passed ? 'passed' : 'failed'
                      }`}
                    >
                      {result.result}
                    </span>
                  </div>

                  <div className="history-endpoint">
                    <span
                      className={`contract-method ${result.method?.toLowerCase()}`}
                    >
                      {result.method}
                    </span>

                    <code>{result.endpoint}</code>
                  </div>

                  <div className="history-result-meta">
                    <span>
                      Status: {result.actualStatus} / {result.expectedStatus}
                    </span>

                    <span>
                      Schema: {result.schemaPassed ? 'Passed' : 'Failed'}
                    </span>

                    <span>
                      Latency: {result.latencyMs} ms
                    </span>
                  </div>

                  {result.validationErrors && (
                    <pre className="history-validation-errors">
                      {result.validationErrors}
                    </pre>
                  )}

                  {result.responseBody && (
                    <details className="history-response">
                      <summary>View saved response body</summary>
                      <pre>{result.responseBody}</pre>
                    </details>
                  )}

                </article>
              ))}

            </div>
          </div>
        )}

      </section>

      <div className="contracts-content">

        <div className="contracts-content-header">
          <div>
            <h2>Contract Definitions</h2>
            <p>Manage and execute your API response contracts.</p>
          </div>

          <div className="contracts-search">
            <Search size={16} />

            <input
              type="text"
              placeholder="Search contracts..."
              value={searchTerm}
              onChange={(event) => setSearchTerm(event.target.value)}
            />
          </div>
        </div>

        <div className="contracts-filters">
          {['All', 'Enabled', 'Disabled'].map((item) => (
            <button
              key={item}
              className={filter === item ? 'active' : ''}
              onClick={() => setFilter(item)}
            >
              {item}
            </button>
          ))}
        </div>

        {loading ? (
          <div className="contracts-empty">
            <LoaderCircle className="contracts-spinner" size={27} />
            <p>Loading contracts...</p>
          </div>
        ) : !selectedSandbox ? (
          <div className="contracts-empty">
            <FileCheck2 size={32} />
            <h3>No sandbox available</h3>
            <p>Create a sandbox before defining API contracts.</p>
          </div>
        ) : filteredContracts.length === 0 ? (
          <div className="contracts-empty">
            <FileCheck2 size={32} />

            <h3>No contracts found</h3>

            <p>
              {contracts.length === 0
                ? 'Create your first API contract to start validating responses.'
                : 'Try changing your search or filter.'}
            </p>

            {contracts.length === 0 && (
              <button
                className="contracts-primary-btn"
                onClick={openCreateModal}
              >
                <Plus size={16} />
                Create Contract
              </button>
            )}
          </div>
        ) : (
          <div className="contracts-list">

            {filteredContracts.map((contract) => {
              const result = validationResults[contract.id]
              const isRunning = runningId === contract.id

              return (
                <div className="contract-card" key={contract.id}>

                  <div className="contract-card-top">

                    <div className="contract-title-group">
                      <div className="contract-file-icon">
                        <FileCheck2 size={19} />
                      </div>

                      <div>
                        <h3>{contract.name}</h3>

                        <span className="contract-id">
                          CONTRACT #{contract.id}
                        </span>
                      </div>
                    </div>

                    <span
                      className={`contract-status ${
                        contract.enabled ? 'enabled' : 'disabled'
                      }`}
                    >
                      <span />
                      {contract.enabled ? 'Enabled' : 'Disabled'}
                    </span>

                  </div>

                  <div className="contract-endpoint">

                    <span
                      className={`contract-method ${contract.method?.toLowerCase()}`}
                    >
                      {contract.method}
                    </span>

                    <code>{contract.endpointPath}</code>

                  </div>

                  <div className="contract-expectations">

                    <div>
                      <span>Expected Status</span>
                      <strong>{contract.expectedStatus}</strong>
                    </div>

                    <div>
                      <span>Schema Validation</span>

                      <strong>
                        <Code2 size={14} />
                        JSON Schema
                      </strong>
                    </div>

                  </div>

                  {result && (
                    <div
                      className={`contract-result ${
                        result.passed ? 'passed' : 'failed'
                      }`}
                    >

                      <div className="contract-result-heading">
                        {result.passed ? (
                          <CheckCircle2 size={18} />
                        ) : (
                          <XCircle size={18} />
                        )}

                        <strong>
                          {result.result || (result.passed ? 'PASS' : 'FAIL')}
                        </strong>

                        <span>
                          {result.latencyMs != null
                            ? `${result.latencyMs} ms`
                            : ''}
                        </span>
                      </div>

                      <div className="contract-result-details">
                        <span>
                          Status: {result.actualStatus ?? 'N/A'} / {result.expectedStatus}
                        </span>

                        <span>
                          Schema: {result.schemaPassed ? 'Passed' : 'Failed'}
                        </span>
                      </div>

                      {result.error ? (
                        <div className="contract-validation-errors">
                          <p>{result.error}</p>
                        </div>
                      ) : result.validationErrors?.length > 0 ? (
                        <div className="contract-validation-errors">
                          {result.validationErrors.map((error, index) => (
                            <p key={index}>{error}</p>
                          ))}
                        </div>
                      ) : null}

                    </div>
                  )}

                  <div className="contract-card-footer">

                    <div className="contract-actions-left">
                      <button
                        className="contract-run-btn"
                        onClick={() => handleValidate(contract)}
                        disabled={
                          !contract.enabled ||
                          isRunning ||
                          runningAll ||
                          runningId !== null
                        }
                      >
                        {isRunning ? (
                          <LoaderCircle className="contracts-spinner" size={15} />
                        ) : (
                          <Play size={15} />
                        )}

                        {isRunning ? 'Validating...' : 'Run Validation'}
                      </button>
                    </div>

                    <div className="contract-actions-right">

                      <button
                        className="contract-icon-btn"
                        title={
                          contract.enabled
                            ? 'Disable contract'
                            : 'Enable contract'
                        }
                        onClick={() => handleToggle(contract)}
                        disabled={runningAll || runningId !== null}
                      >
                        {contract.enabled ? (
                          <XCircle size={16} />
                        ) : (
                          <CheckCircle2 size={16} />
                        )}
                      </button>

                      <button
                        className="contract-icon-btn"
                        title="Edit contract"
                        onClick={() => openEditModal(contract)}
                        disabled={runningAll || runningId !== null}
                      >
                        <Pencil size={16} />
                      </button>

                      <button
                        className="contract-icon-btn delete"
                        title="Delete contract"
                        onClick={() => handleDelete(contract)}
                        disabled={runningAll || runningId !== null}
                      >
                        <Trash2 size={16} />
                      </button>

                    </div>

                  </div>

                </div>
              )
            })}

          </div>
        )}

      </div>

      {showModal && (
        <div
          className="contracts-modal-overlay"
          onClick={closeModal}
        >

          <div
            className="contracts-modal"
            onClick={(event) => event.stopPropagation()}
          >

            <div className="contracts-modal-header">
              <div>
                <h2>
                  {editingContract ? 'Edit Contract' : 'Create API Contract'}
                </h2>

                <p>
                  Define the expected behaviour of an API endpoint.
                </p>
              </div>

              <button
                className="contract-icon-btn"
                onClick={closeModal}
                disabled={saving}
              >
                <X size={19} />
              </button>
            </div>

            <form onSubmit={handleSave}>

              <div className="contracts-form-group">
                <label>Contract Name</label>

                <input
                  name="name"
                  value={form.name}
                  onChange={handleFormChange}
                  placeholder="e.g. Get Single Post Contract"
                  required
                  maxLength={100}
                />
              </div>

              <div className="contracts-form-row">

                <div className="contracts-form-group">
                  <label>HTTP Method</label>

                  <select
                    name="method"
                    value={form.method}
                    onChange={handleFormChange}
                  >
                    {['GET', 'POST', 'PUT', 'PATCH', 'DELETE'].map((method) => (
                      <option key={method} value={method}>
                        {method}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="contracts-form-group">
                  <label>Expected Status</label>

                  <input
                    type="number"
                    name="expectedStatus"
                    value={form.expectedStatus}
                    onChange={handleFormChange}
                    min="100"
                    max="599"
                    required
                  />
                </div>

              </div>

              <div className="contracts-form-group">
                <label>Endpoint Path</label>

                <input
                  name="endpointPath"
                  value={form.endpointPath}
                  onChange={handleFormChange}
                  placeholder="/posts/1"
                  required
                  maxLength={2048}
                />
              </div>

              <div className="contracts-form-group">

                <div className="contracts-schema-label">
                  <label>Expected JSON Schema</label>
                  <span>JSON</span>
                </div>

                <textarea
                  name="schemaJson"
                  value={form.schemaJson}
                  onChange={handleFormChange}
                  rows={12}
                  spellCheck="false"
                  required
                />

                <small>
                  Define required properties and expected data types for the API response.
                </small>
              </div>

              <label className="contracts-checkbox">
                <input
                  type="checkbox"
                  name="enabled"
                  checked={form.enabled}
                  onChange={handleFormChange}
                />

                <span>Enable this contract</span>
              </label>

              {modalError && (
                <div className="contracts-modal-error">
                  <AlertTriangle size={16} />
                  {modalError}
                </div>
              )}

              <div className="contracts-modal-actions">

                <button
                  type="button"
                  className="contracts-cancel-btn"
                  onClick={closeModal}
                  disabled={saving}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="contracts-primary-btn"
                  disabled={saving}
                >
                  {saving ? (
                    <LoaderCircle className="contracts-spinner" size={16} />
                  ) : (
                    <FileCheck2 size={16} />
                  )}

                  {saving
                    ? 'Saving...'
                    : editingContract
                      ? 'Save Changes'
                      : 'Create Contract'}
                </button>

              </div>

            </form>

          </div>

        </div>
      )}

    </div>
  )
}
