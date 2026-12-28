import { useEffect, useState } from 'react'
import {
  Send,
  Plus,
  Trash2,
  Terminal,
  Clock3,
  CheckCircle2,
  XCircle,
  LoaderCircle,
  Code2,
} from 'lucide-react'

import {
  getSandboxes,
  sendProxyRequest,
} from '../services/api'

import './APIConsole.css'

function APIConsole() {
  const [sandboxes, setSandboxes] = useState([])
  const [sandboxId, setSandboxId] = useState('')
  const [method, setMethod] = useState('GET')
  const [path, setPath] = useState('/posts/1')
  const [headers, setHeaders] = useState([{ key: '', value: '' }])
  const [body, setBody] = useState('')
  const [loading, setLoading] = useState(false)
  const [response, setResponse] = useState(null)
  const [requestError, setRequestError] = useState('')
  const [responseTime, setResponseTime] = useState(null)

  useEffect(() => {
    const loadSandboxes = async () => {
      try {
        const result = await getSandboxes()

        const enabledSandboxes = result.data.filter(
          (item) => item.enabled,
        )

        setSandboxes(enabledSandboxes)

        if (enabledSandboxes.length > 0) {
          setSandboxId(String(enabledSandboxes[0].id))
        }
      } catch {
        setRequestError(
          'Unable to load sandboxes. Please check the backend connection.',
        )
      }
    }

    loadSandboxes()
  }, [])

  const addHeader = () => {
    setHeaders((current) => [
      ...current,
      { key: '', value: '' },
    ])
  }

  const updateHeader = (index, field, value) => {
    setHeaders((current) =>
      current.map((header, i) =>
        i === index
          ? { ...header, [field]: value }
          : header,
      ),
    )
  }

  const removeHeader = (index) => {
    setHeaders((current) =>
      current.filter((_, i) => i !== index),
    )
  }

  // SEND API REQUEST
  const handleSendRequest = async () => {
    setRequestError('')
    setResponse(null)
    setResponseTime(null)

    if (!sandboxId) {
      setRequestError('Please select an active sandbox.')
      return
    }

    if (!path.trim() || !path.startsWith('/')) {
      setRequestError(
        'Enter a valid relative endpoint starting with /.',
      )
      return
    }

    if (!['GET', 'DELETE'].includes(method) && body.trim()) {
      try {
        JSON.parse(body)
      } catch {
        setRequestError(
          'Invalid JSON format. Please check your request body.',
        )
        return
      }
    }

    const requestHeaders = {}

    headers.forEach(({ key, value }) => {
      if (key.trim()) {
        requestHeaders[key.trim()] = value
      }
    })

    setLoading(true)

    const startTime = performance.now()

    try {
      const result = await sendProxyRequest(sandboxId, {
        method,
        path: path.trim(),
        headers: requestHeaders,
        body: ['GET', 'DELETE'].includes(method) ? '' : body,
      })

      setResponse({
        status: result.status,
        data: result.data,
      })

      setResponseTime(
        Math.round(performance.now() - startTime),
      )
    } catch (error) {
      setResponse({
        status: error.response?.status || 'Error',
        data: error.response?.data || null,
      })

      setResponseTime(
        Math.round(performance.now() - startTime),
      )

      setRequestError(
        error.response?.data?.message ||
        error.message ||
        'Request failed.',
      )
    } finally {
      setLoading(false)
    }
  }

  // FORMAT RESPONSE
  const formatResponse = (data) => {
    if (data === null || data === undefined) {
      return 'No response body'
    }

    if (typeof data === 'string') {
      try {
        return JSON.stringify(
          JSON.parse(data),
          null,
          2,
        )
      } catch {
        return data
      }
    }

    return JSON.stringify(data, null, 2)
  }

  return (
    <section className="api-console-page">

      <div className="page-heading">
        <div>
          <span className="eyebrow">DEVELOPER TOOLS</span>

          <h1>API Console</h1>

          <p>
            Send requests through your sandbox and inspect API responses.
          </p>
        </div>

        <div className="console-heading-icon">
          <Terminal size={22} />
        </div>
      </div>

      <div className="console-workspace">

        {/* REQUEST BUILDER */}

        <div className="console-request-panel">

          <div className="console-panel-heading">
            <div>
              <h2>Request Builder</h2>
              <p>Configure and execute your API request.</p>
            </div>

            <Code2 size={19} />
          </div>

          <div className="console-form-group">
            <label>ENVIRONMENT</label>

            <select
              value={sandboxId}
              onChange={(event) =>
                setSandboxId(event.target.value)
              }
              disabled={sandboxes.length === 0}
            >
              {sandboxes.length === 0 ? (
                <option value="">No active sandboxes</option>
              ) : (
                sandboxes.map((sandbox) => (
                  <option
                    key={sandbox.id}
                    value={sandbox.id}
                  >
                    {sandbox.name}
                  </option>
                ))
              )}
            </select>
          </div>

          <div className="console-form-group">
            <label>REQUEST URL</label>

            <div className="console-url-row">

              <select
                className="method-select"
                value={method}
                onChange={(event) =>
                  setMethod(event.target.value)
                }
              >
                {['GET', 'POST', 'PUT', 'PATCH', 'DELETE'].map(
                  (item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ),
                )}
              </select>

              <input
                type="text"
                value={path}
                onChange={(event) =>
                  setPath(event.target.value)
                }
                placeholder="/posts/1"
              />

            </div>

            <small>
              Enter a relative endpoint, for example /posts/1
            </small>
          </div>

          <div className="console-section-divider" />

          {/* HEADERS */}

          <div className="console-subsection-heading">
            <div>
              <h3>Headers</h3>
              <span>Optional request headers</span>
            </div>

            <button
              className="console-add-button"
              onClick={addHeader}
              type="button"
            >
              <Plus size={15} /> Add
            </button>
          </div>

          <div className="console-headers">

            {headers.map((header, index) => (
              <div
                className="console-header-row"
                key={index}
              >

                <input
                  value={header.key}
                  onChange={(event) =>
                    updateHeader(
                      index,
                      'key',
                      event.target.value,
                    )
                  }
                  placeholder="Header name"
                />

                <input
                  value={header.value}
                  onChange={(event) =>
                    updateHeader(
                      index,
                      'value',
                      event.target.value,
                    )
                  }
                  placeholder="Value"
                />

                <button
                  className="console-remove-button"
                  onClick={() => removeHeader(index)}
                  aria-label="Remove header"
                  type="button"
                >
                  <Trash2 size={15} />
                </button>

              </div>
            ))}

          </div>

          {/* REQUEST BODY */}

          {!['GET', 'DELETE'].includes(method) && (
            <>
              <div className="console-section-divider" />

              <div className="console-subsection-heading">
                <div>
                  <h3>Request Body</h3>
                  <span>JSON payload</span>
                </div>
              </div>

              <textarea
                className="console-body-editor"
                value={body}
                onChange={(event) =>
                  setBody(event.target.value)
                }
                placeholder={'{\n  "title": "Hello World",\n  "body": "Testing API",\n  "userId": 1\n}'}
                spellCheck="false"
              />
            </>
          )}

          {/* SEND BUTTON */}

          <button
            className="console-send-button"
            onClick={handleSendRequest}
            disabled={loading || !sandboxId}
            type="button"
          >
            {loading ? (
              <>
                <LoaderCircle
                  size={17}
                  className="console-spinner"
                />
                Sending Request...
              </>
            ) : (
              <>
                <Send size={16} />
                Send Request
              </>
            )}
          </button>

        </div>

        {/* RESPONSE PANEL */}

        <div className="console-response-panel">

          <div className="console-panel-heading">
            <div>
              <h2>Response</h2>
              <p>Inspect the result returned by your API.</p>
            </div>

            <Terminal size={19} />
          </div>

          {!response && !loading && (
            <div className="console-response-empty">

              <div className="console-empty-icon">
                <Code2 size={28} />
              </div>

              <h3>Ready to test</h3>

              <p>
                Your API response will appear here after you send a request.
              </p>

              {requestError && (
                <div className="console-error-message">
                  {requestError}
                </div>
              )}

            </div>
          )}

          {loading && (
            <div className="console-response-empty">

              <LoaderCircle
                size={30}
                className="console-spinner"
              />

              <h3>Waiting for response...</h3>

              <p>
                Your request is being processed by the sandbox.
              </p>

            </div>
          )}

          {response && (
            <div className="console-response-content">

              <div className="console-response-meta">

                <div
                  className={`console-status ${
                    typeof response.status === 'number' &&
                    response.status >= 200 &&
                    response.status < 300
                      ? 'success'
                      : 'failed'
                  }`}
                >
                  {typeof response.status === 'number' &&
                  response.status >= 200 &&
                  response.status < 300 ? (
                    <CheckCircle2 size={15} />
                  ) : (
                    <XCircle size={15} />
                  )}

                  {response.status}
                </div>

                <div className="console-time">
                  <Clock3 size={14} />
                  {responseTime} ms
                </div>

              </div>

              {requestError && (
                <div className="console-error-message">
                  {requestError}
                </div>
              )}

              <div className="console-response-body">

                <div className="console-response-body-heading">
                  <span>RESPONSE BODY</span>
                  <span>JSON</span>
                </div>

                <pre>
                  {formatResponse(response.data)}
                </pre>

              </div>

            </div>
          )}

        </div>

      </div>

    </section>
  )
}

export default APIConsole
