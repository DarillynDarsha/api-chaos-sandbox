import { useState } from 'react'
import {
  Activity,
  ArrowRight,
  Code2,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  Plus,
  ShieldCheck,
  User,
  Zap,
  LogIn,
  BarChart3,
  Users,
} from 'lucide-react'

import {
  loginUser,
  registerUser,
  saveAuthSession,
} from '../services/api'

import './Login.css'

function Login({ onAuthenticated }) {
  const [mode, setMode] = useState('login')
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [rememberMe, setRememberMe] = useState(true)

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
  })

  const updateField = (e) => {
    setForm((previous) => ({
      ...previous,
      [e.target.name]: e.target.value,
    }))
  }

  const switchMode = (nextMode) => {
    setMode(nextMode)
    setError('')
    setShowPassword(false)
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')

    if (loading) return

    setLoading(true)

    try {
      const response =
        mode === 'login'
          ? await loginUser({
              email: form.email.trim(),
              password: form.password,
            })
          : await registerUser({
              fullName: form.fullName.trim(),
              email: form.email.trim(),
              password: form.password,
            })

      saveAuthSession(response.data)
      onAuthenticated(response.data)

    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Something went wrong. Please try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="chaos-auth">

      {/* LEFT HERO */}

      <section className="chaos-hero">

        <div className="hero-overlay" />

        <header className="chaos-brand">

          <div className="brand-icon">
            <Code2 size={28} strokeWidth={2.2} />
          </div>

          <div>
            <h1>chaos<span>lab</span></h1>
            <p>API CONTRACT & CHAOS SANDBOX</p>
          </div>

        </header>

        <div className="hero-content">

          <div className="hero-eyebrow">
            <span />
            ENGINEER WITH CONFIDENCE
          </div>

          <h2>
            Break APIs.
            <br />
            <span>Build Resilience.</span>
          </h2>

          <p className="hero-description">
            Discover weaknesses, simulate failures
            and validate your API contracts — all in one workspace.
          </p>

          <div className="hero-features">

            <div>
              <span className="feature-icon">
                <Activity size={19} />
              </span>
              <p>Real-time API monitoring</p>
            </div>

            <div>
              <span className="feature-icon">
                <Zap size={19} />
              </span>
              <p>Chaos & failure simulation</p>
            </div>

            <div>
              <span className="feature-icon">
                <ShieldCheck size={19} />
              </span>
              <p>Contract validation & regression</p>
            </div>

          </div>

          <div className="hero-stats">

            <div>
              <BarChart3 size={22} />
              <section>
                <strong>99.9%</strong>
                <span>Uptime Target</span>
              </section>
            </div>

            <div>
              <Zap size={22} />
              <section>
                <strong>Real-time</strong>
                <span>Insights</span>
              </section>
            </div>

            <div>
              <Users size={22} />
              <section>
                <strong>Dev-First</strong>
                <span>Platform</span>
              </section>
            </div>

          </div>

        </div>

        <footer className="hero-footer">
          © 2026 ChaosLab · API Contract & Chaos Sandbox
        </footer>

      </section>


      {/* RIGHT LOGIN PANEL */}

      <section className="chaos-auth-panel">

        <div className="auth-glass-card">

          <div className="auth-card-brand">

            <div className="brand-icon">
              <Code2 size={27} strokeWidth={2.2} />
            </div>

            <div>
              <h2>chaos<span>lab</span></h2>
              <p>API CONTRACT & CHAOS SANDBOX</p>
            </div>

          </div>


          <div className="auth-heading">

            <h2>
              {mode === 'login'
                ? 'Welcome back.'
                : 'Create your account.'
              }
            </h2>

            <p>
              {mode === 'login'
                ? 'Sign in to continue building resilient APIs.'
                : 'Create your account and start testing APIs.'
              }
            </p>

          </div>


          <div className="auth-switch">

            <button
              type="button"
              className={mode === 'login' ? 'active' : ''}
              onClick={() => switchMode('login')}
            >
              <User size={17} />
              Sign In
            </button>

            <button
              type="button"
              className={mode === 'register' ? 'active' : ''}
              onClick={() => switchMode('register')}
            >
              <Plus size={19} />
              Create Account
            </button>

          </div>


          <form
            onSubmit={handleSubmit}
            className="chaos-auth-form"
          >

            {mode === 'register' && (
              <div className="auth-input">

                <User size={19} />

                <input
                  type="text"
                  name="fullName"
                  placeholder="Full name"
                  value={form.fullName}
                  onChange={updateField}
                  autoComplete="name"
                  maxLength={100}
                  required
                />

              </div>
            )}


            <div className="auth-input">

              <Mail size={19} />

              <input
                type="email"
                name="email"
                placeholder="Email address"
                value={form.email}
                onChange={updateField}
                autoComplete="email"
                maxLength={150}
                required
              />

            </div>


            <div className="auth-input">

              <LockKeyhole size={19} />

              <input
                type={showPassword ? 'text' : 'password'}
                name="password"
                placeholder="Password"
                value={form.password}
                onChange={updateField}
                autoComplete={
                  mode === 'login'
                    ? 'current-password'
                    : 'new-password'
                }
                minLength={8}
                maxLength={72}
                required
              />

              <button
                type="button"
                className="password-eye"
                onClick={() => setShowPassword(!showPassword)}
                aria-label="Toggle password visibility"
              >
                {showPassword
                  ? <EyeOff size={19} />
                  : <Eye size={19} />
                }
              </button>

            </div>


            {mode === 'login' && (
              <div className="auth-options">

                <label>
                  <input
                    type="checkbox"
                    checked={rememberMe}
                    onChange={(e) => setRememberMe(e.target.checked)}
                  />
                  Remember me
                </label>

                <span className="forgot-placeholder">
                  Secure sign in
                </span>

              </div>
            )}


            {error && (
              <div className="auth-error" role="alert">
                {error}
              </div>
            )}


            <button
              className="auth-submit"
              type="submit"
              disabled={loading}
            >

              <LogIn size={19} />

              {loading
                ? 'Please wait...'
                : mode === 'login'
                  ? 'Sign In to Workspace'
                  : 'Create Account'
              }

              {!loading && <ArrowRight size={18} />}

            </button>

          </form>


          <div className="auth-security">

            <ShieldCheck size={22} />

            <p>
              Your workspace is protected with secure
              token-based authentication.
            </p>

          </div>

        </div>

      </section>

    </main>
  )
}

export default Login
