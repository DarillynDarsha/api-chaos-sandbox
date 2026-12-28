import { useState } from 'react'

import {
  UserRound,
  ShieldCheck,
  LockKeyhole,
  Monitor,
  Fingerprint,
  LogOut,
  CheckCircle2,
  Copy,
  CalendarDays,
  Pencil,
  X,
  Save,
  LoaderCircle,
  Mail,
  User,
  AlertCircle,
} from 'lucide-react'

import {
  getAuthToken,
  updateUserProfile,
} from '../services/api'

import './Settings.css'

function Settings({ user, onLogout, onProfileUpdated }) {
  const token = getAuthToken()

  const [editing, setEditing] = useState(false)
  const [saving, setSaving] = useState(false)

  const [fullName, setFullName] = useState(user?.fullName || '')
  const [email, setEmail] = useState(user?.email || '')

  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const accountId = user?.userId || 'Not available'


  const copyAccountId = async () => {
    try {
      await navigator.clipboard.writeText(String(accountId))
    } catch {
      setError('Unable to copy account ID.')
    }
  }

  const handleEdit = () => {
    setFullName(user?.fullName || '')
    setEmail(user?.email || '')
    setMessage('')
    setError('')
    setEditing(true)
  }

  const handleCancel = () => {
    setFullName(user?.fullName || '')
    setEmail(user?.email || '')
    setEditing(false)
    setMessage('')
    setError('')
  }

  const handleSave = async (event) => {
    event.preventDefault()

    setError('')
    setMessage('')

    const trimmedName = fullName.trim()
    const trimmedEmail = email.trim()

    if (!trimmedName) {
      setError('Full name is required.')
      return
    }

    if (!trimmedEmail) {
      setError('Email address is required.')
      return
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      setError('Please enter a valid email address.')
      return
    }

    setSaving(true)

    try {
      const response = await updateUserProfile({
        fullName: trimmedName,
        email: trimmedEmail,
      })

      const updatedUser = {
        userId: response.data.userId,
        fullName: response.data.fullName,
        email: response.data.email,
      }

      onProfileUpdated?.(updatedUser)

      setFullName(updatedUser.fullName)
      setEmail(updatedUser.email)

      setEditing(false)
      setMessage('Your profile has been updated successfully.')
    } catch (err) {
      const status = err.response?.status

      if (status === 409) {
        setError('This email address is already registered.')
      } else if (status === 401) {
        setError('Your session has expired. Please sign in again.')
      } else if (status === 400) {
        setError(
          err.response?.data?.message ||
          'Please check your profile information.',
        )
      } else {
        setError(
          err.response?.data?.message ||
          'Unable to update your profile. Please try again.',
        )
      }
    } finally {
      setSaving(false)
    }
  }

  const initials = user?.fullName
    ?.trim()
    .split(/\s+/)
    .map((part) => part[0])
    .join('')
    .slice(0, 2)
    .toUpperCase() || 'DD'

  return (
    <div className="settings-page">

      {/* PAGE HEADER */}

      <section className="settings-heading">
        <div>
          <div className="settings-eyebrow">
            <span />
            WORKSPACE PREFERENCES
          </div>

          <h1>Settings</h1>

          <p>
            Manage your account information and workspace security.
          </p>
        </div>
      </section>

      {/* ACCOUNT SECTION */}

      <section className="settings-section">

        <div className="settings-section-heading">
          <div className="settings-section-icon">
            <UserRound size={19} />
          </div>

          <div>
            <h2>Account Information</h2>
            <p>Your ChaosLab account details.</p>
          </div>
        </div>

        <div className="settings-card">

          <div className="settings-profile-header">

            <div className="settings-avatar">
              {initials}
            </div>

            <div className="settings-profile-info">
              <h3>{user?.fullName || 'Developer'}</h3>
              <span>{user?.email || 'Email unavailable'}</span>
            </div>

            <span className="settings-account-badge">
              <CheckCircle2 size={13} />
              Active account
            </span>

          </div>

          <div className="settings-divider" />

          {editing ? (

            <form
              className="settings-edit-form"
              onSubmit={handleSave}
            >

              <div className="settings-edit-heading">
                <div>
                  <h3>Edit Profile</h3>
                  <p>Update your account information.</p>
                </div>

                <button
                  type="button"
                  className="settings-cancel-icon"
                  onClick={handleCancel}
                  disabled={saving}
                  aria-label="Cancel editing"
                >
                  <X size={18} />
                </button>
              </div>

              <div className="settings-form-grid">

                <div className="settings-form-group">
                  <label htmlFor="profile-name">
                    Full Name
                  </label>

                  <div className="settings-input-wrapper">
                    <User size={16} />

                    <input
                      id="profile-name"
                      type="text"
                      value={fullName}
                      onChange={(event) =>
                        setFullName(event.target.value)
                      }
                      maxLength={100}
                      placeholder="Enter your full name"
                      disabled={saving}
                    />
                  </div>
                </div>

                <div className="settings-form-group">
                  <label htmlFor="profile-email">
                    Email Address
                  </label>

                  <div className="settings-input-wrapper">
                    <Mail size={16} />

                    <input
                      id="profile-email"
                      type="email"
                      value={email}
                      onChange={(event) =>
                        setEmail(event.target.value)
                      }
                      maxLength={150}
                      placeholder="Enter your email address"
                      disabled={saving}
                    />
                  </div>
                </div>

              </div>

              <div className="settings-form-note">
                <LockKeyhole size={14} />
                Your updated email will also be used for future logins.
              </div>

              {error && (
                <div className="settings-feedback settings-feedback-error">
                  <AlertCircle size={16} />
                  <span>{error}</span>
                </div>
              )}

              <div className="settings-form-actions">

                <button
                  type="button"
                  className="settings-secondary-button"
                  onClick={handleCancel}
                  disabled={saving}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="settings-save-button"
                  disabled={saving}
                >
                  {saving ? (
                    <>
                      <LoaderCircle size={15} className="settings-spinner" />
                      Saving...
                    </>
                  ) : (
                    <>
                      <Save size={15} />
                      Save Changes
                    </>
                  )}
                </button>

              </div>

            </form>

          ) : (

            <>

              <div className="settings-details-grid">

                <div className="settings-detail">
                  <span>FULL NAME</span>
                  <strong>{user?.fullName || 'Not available'}</strong>
                </div>

                <div className="settings-detail">
                  <span>EMAIL ADDRESS</span>
                  <strong>{user?.email || 'Not available'}</strong>
                </div>

                <div className="settings-detail">
                  <span>ACCOUNT ID</span>

                  <div className="settings-id-value">
                    <strong>{accountId}</strong>

                    {user?.userId && (
                      <button
                        type="button"
                        onClick={copyAccountId}
                        title="Copy account ID"
                      >
                        <Copy size={14} />
                      </button>
                    )}
                  </div>
                </div>

                <div className="settings-detail">
                  <span>ACCOUNT TYPE</span>
                  <strong>Registered User</strong>
                </div>

              </div>

              <div className="settings-edit-footer">

                <div className="settings-info-note">
                  <LockKeyhole size={16} />

                  <span>
                    Your profile information is protected by JWT authentication.
                  </span>
                </div>

                <button
                  type="button"
                  className="settings-edit-button"
                  onClick={handleEdit}
                >
                  <Pencil size={15} />
                  Edit Profile
                </button>

              </div>

            </>

          )}

          {message && (
            <div className="settings-feedback settings-feedback-success">
              <CheckCircle2 size={16} />
              <span>{message}</span>
            </div>
          )}

        </div>

      </section>

      {/* WORKSPACE SECTION */}

      <section className="settings-section">

        <div className="settings-section-heading">
          <div className="settings-section-icon">
            <Monitor size={19} />
          </div>

          <div>
            <h2>Workspace Preferences</h2>
            <p>Information about your current environment.</p>
          </div>
        </div>

        <div className="settings-card">

          <div className="settings-workspace-row">

            <div className="settings-workspace-icon">
              <Fingerprint size={22} />
            </div>

            <div className="settings-workspace-info">
              <strong>ChaosLab Workspace</strong>
              <span>API Contract & Chaos Sandbox</span>
            </div>

            <span className="settings-environment">
              <i />
              LOCAL ENVIRONMENT
            </span>

          </div>

          <div className="settings-divider" />

          <div className="settings-details-grid">

            <div className="settings-detail">
              <span>WORKSPACE NAME</span>
              <strong>ChaosLab</strong>
            </div>

            <div className="settings-detail">
              <span>ENVIRONMENT</span>
              <strong>Local Environment</strong>
            </div>

            <div className="settings-detail">
              <span>INTERFACE THEME</span>
              <strong>Dark Theme</strong>
            </div>

            <div className="settings-detail">
              <span>DASHBOARD REFRESH</span>
              <strong>Every 10 seconds</strong>
            </div>

          </div>

        </div>

      </section>

      {/* SECURITY SECTION */}

      <section className="settings-section">

        <div className="settings-section-heading">
          <div className="settings-section-icon">
            <ShieldCheck size={19} />
          </div>

          <div>
            <h2>Security & Session</h2>
            <p>Review your current authentication session.</p>
          </div>
        </div>

        <div className="settings-card">

          <div className="settings-security-row">

            <div className="settings-security-icon">
              <ShieldCheck size={21} />
            </div>

            <div className="settings-security-info">
              <strong>Authentication Status</strong>
              <span>JWT-based authentication</span>
            </div>

            <span className={`settings-session-badge ${token ? 'session-active' : 'session-inactive'}`}>
              <i />
              {token ? 'SESSION ACTIVE' : 'NO ACTIVE SESSION'}
            </span>

          </div>

          <div className="settings-divider" />

          <div className="settings-security-row">

            <div className="settings-security-icon">
              <LockKeyhole size={20} />
            </div>

            <div className="settings-security-info">
              <strong>Password Management</strong>
              <span>Password change functionality is not available yet.</span>
            </div>

            <span className="settings-coming-soon">
              Coming Soon
            </span>

          </div>

          <div className="settings-divider" />

          <div className="settings-logout-row">

            <div>
              <strong>Sign out of ChaosLab</strong>
              <span>End your current authenticated session.</span>
            </div>

            <button
              type="button"
              className="settings-logout-button"
              onClick={onLogout}
            >
              <LogOut size={15} />
              Sign out
            </button>

          </div>

        </div>

      </section>

      {/* FOOTER */}

      <footer className="settings-footer">
        <span>ChaosLab · API Contract & Chaos Sandbox</span>

        <span>
          <CalendarDays size={13} />
          Account settings
        </span>
      </footer>

    </div>
  )
}

export default Settings
