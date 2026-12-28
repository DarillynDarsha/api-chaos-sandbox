import axios from 'axios'

const TOKEN_KEY = 'chaoslab_token'
const USER_KEY = 'chaoslab_user'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// =========================================
// AUTHENTICATION
// =========================================

export const loginUser = (data) =>
  api.post('/auth/login', data)

export const registerUser = (data) =>
  api.post('/auth/register', data)

export const saveAuthSession = (authResponse) => {
  localStorage.setItem(TOKEN_KEY, authResponse.token)

  localStorage.setItem(
    USER_KEY,
    JSON.stringify({
      userId: authResponse.userId,
      fullName: authResponse.fullName,
      email: authResponse.email,
    }),
  )
}

export const updateUserProfile = async (data) => {
  const response = await api.put('/auth/profile', data)

  // Save the new JWT and updated user details.
  saveAuthSession(response.data)

  return response
}

export const getAuthToken = () =>
  localStorage.getItem(TOKEN_KEY)

export const getCurrentUser = () => {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export const clearAuthSession = () => {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

// Automatically attach JWT to protected API requests.
api.interceptors.request.use(
  (config) => {
    const token = getAuthToken()

    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }

    return config
  },
  (error) => Promise.reject(error),
)

// =========================================
// SANDBOX APIs
// =========================================

export const getSandboxes = () => api.get('/sandboxes')

export const createSandbox = (data) => api.post('/sandboxes', data)

export const updateSandbox = (id, data) =>
  api.put(`/sandboxes/${id}`, data)

export const deleteSandbox = (id) =>
  api.delete(`/sandboxes/${id}`)

// =========================================
// TRAFFIC APIs
// =========================================

export const getTraffic = () => api.get('/traffic')

export const getSandboxTraffic = (id) =>
  api.get(`/traffic/sandbox/${id}`)

export const getTrafficStats = async () => {
  const [successful, failed] = await Promise.all([
    api.get('/traffic/stats/success'),
    api.get('/traffic/stats/failed'),
  ])

  return {
    successful: successful.data,
    failed: failed.data,
  }
}

// =========================================
// PROXY API
// =========================================

export const sendProxyRequest = (sandboxId, requestData) =>
  api.post(`/sandboxes/${sandboxId}/proxy`, requestData)

// =========================================
// API CONTRACT APIs
// =========================================

export const getContracts = (sandboxId) =>
  api.get(`/sandboxes/${sandboxId}/contracts`)

export const getEnabledContracts = (sandboxId) =>
  api.get(`/sandboxes/${sandboxId}/contracts/enabled`)

export const getContract = (sandboxId, contractId) =>
  api.get(`/sandboxes/${sandboxId}/contracts/${contractId}`)

export const createContract = (sandboxId, data) =>
  api.post(`/sandboxes/${sandboxId}/contracts`, data)

export const updateContract = (sandboxId, contractId, data) =>
  api.put(`/sandboxes/${sandboxId}/contracts/${contractId}`, data)

export const updateContractStatus = (sandboxId, contractId, enabled) =>
  api.patch(
    `/sandboxes/${sandboxId}/contracts/${contractId}/status`,
    { enabled },
  )

export const deleteContract = (sandboxId, contractId) =>
  api.delete(`/sandboxes/${sandboxId}/contracts/${contractId}`)

export const validateContract = (sandboxId, contractId) =>
  api.post(`/sandboxes/${sandboxId}/contracts/${contractId}/validate`)

export const validateAllContracts = (sandboxId) =>
  api.post(`/sandboxes/${sandboxId}/contracts/validate-all`)

// =========================================
// REGRESSION HISTORY APIs
// =========================================

export const getRegressionHistory = (sandboxId) =>
  api.get(`/sandboxes/${sandboxId}/regression-history`)

export const getRegressionRunDetails = (sandboxId, runId) =>
  api.get(`/sandboxes/${sandboxId}/regression-history/${runId}`)

// =========================================
// RESILIENCE REPORT API
// =========================================

export const getResilienceReport = (sandboxId) =>
  api.get(`/sandboxes/${sandboxId}/resilience-report`)

// =========================================
// REAL-TIME TRAFFIC STREAM
// =========================================

export const getTrafficStreamUrl = () =>
  `${api.defaults.baseURL}/traffic/stream`

export default api
