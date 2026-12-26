import { ArrowLeft, ArrowRight, LockKeyhole } from 'lucide-react'
import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { authApi } from '../api/services.js'
import { getErrorMessage } from '../api/client.js'
import Notice from '../components/Notice.jsx'
import { useAuth } from '../context/useAuth.js'

export default function LoginPage() {
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const { authenticate } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const destination = location.state?.from?.pathname || '/'

  const update = (event) => setForm((current) => ({ ...current, [event.target.name]: event.target.value }))

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      authenticate(await authApi.login(form))
      navigate(destination, { replace: true })
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'We could not sign you in with those details.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="auth-page">
      <Link to="/" className="auth-back"><ArrowLeft size={16} /> Back to Krikbuzz</Link>
      <div className="auth-layout">
        <section className="auth-story">
          <span className="brand-lockup auth-brand"><span className="brand-mark">K<span>.</span></span><span className="brand-copy"><strong>krikbuzz</strong><small>LIVE CRICKET</small></span></span>
          <div className="auth-story-copy">
            <span className="eyebrow">YOUR SEAT IS WAITING</span>
            <h1>The game feels<br /><em>better together.</em></h1>
            <p>Pick up where you left off. The next over is just around the corner.</p>
          </div>
          <div className="auth-story-foot"><span className="hero-live-pulse" /> Live scores. Real fans. All cricket.</div>
        </section>

        <section className="auth-card">
          <div className="auth-card-heading">
            <span className="auth-icon"><LockKeyhole size={19} /></span>
            <span className="eyebrow">WELCOME BACK</span>
            <h2>Sign in</h2>
            <p>Use your fan account to continue.</p>
          </div>
          {error && <Notice type="error">{error}</Notice>}
          <form className="form-stack" onSubmit={submit}>
            <label className="field-label" htmlFor="login-email">Email address</label>
            <input id="login-email" name="email" type="email" autoComplete="email" required value={form.email} onChange={update} placeholder="you@example.com" />
            <label className="field-label" htmlFor="login-password">Password</label>
            <input id="login-password" name="password" type="password" autoComplete="current-password" required value={form.password} onChange={update} placeholder="Your password" />
            <button className="button button-primary button-wide" type="submit" disabled={submitting}>
              {submitting ? 'Signing in…' : 'Sign in'} <ArrowRight size={17} />
            </button>
          </form>
          <p className="auth-switch">New to the match? <Link to="/signup">Create a fan account</Link></p>
        </section>
      </div>
    </div>
  )
}
