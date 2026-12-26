import { ArrowLeft, ArrowRight, UserRoundPlus } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { authApi } from '../api/services.js'
import { getErrorMessage } from '../api/client.js'
import Notice from '../components/Notice.jsx'
import { useAuth } from '../context/useAuth.js'

export default function SignupPage() {
  const [form, setForm] = useState({ username: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const { authenticate } = useAuth()
  const navigate = useNavigate()

  const update = (event) => setForm((current) => ({ ...current, [event.target.name]: event.target.value }))

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      authenticate(await authApi.signup(form))
      navigate('/', { replace: true })
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'We could not create your account.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="auth-page">
      <Link to="/" className="auth-back"><ArrowLeft size={16} /> Back to Krikbuzz</Link>
      <div className="auth-layout">
        <section className="auth-story signup-story">
          <span className="brand-lockup auth-brand"><span className="brand-mark">K<span>.</span></span><span className="brand-copy"><strong>krikbuzz</strong><small>LIVE CRICKET</small></span></span>
          <div className="auth-story-copy">
            <span className="eyebrow">THE CROWD IS HERE</span>
            <h1>Make every<br /><em>over count.</em></h1>
            <p>Predict, chat, and follow every delivery with fans who get it.</p>
          </div>
          <div className="auth-story-foot"><span className="hero-live-pulse" /> Your next matchday starts here.</div>
        </section>

        <section className="auth-card">
          <div className="auth-card-heading">
            <span className="auth-icon"><UserRoundPlus size={19} /></span>
            <span className="eyebrow">JOIN THE CROWD</span>
            <h2>Create your account</h2>
            <p>It only takes a moment to get in the game.</p>
          </div>
          {error && <Notice type="error">{error}</Notice>}
          <form className="form-stack" onSubmit={submit}>
            <label className="field-label" htmlFor="signup-username">Username</label>
            <input id="signup-username" name="username" type="text" autoComplete="username" minLength="3" maxLength="40" required value={form.username} onChange={update} placeholder="Your matchday name" />
            <label className="field-label" htmlFor="signup-email">Email address</label>
            <input id="signup-email" name="email" type="email" autoComplete="email" maxLength="254" required value={form.email} onChange={update} placeholder="you@example.com" />
            <label className="field-label" htmlFor="signup-password">Password</label>
            <input id="signup-password" name="password" type="password" autoComplete="new-password" minLength="8" maxLength="72" required value={form.password} onChange={update} placeholder="At least 8 characters" />
            <button className="button button-primary button-wide" type="submit" disabled={submitting}>
              {submitting ? 'Creating account…' : 'Create fan account'} <ArrowRight size={17} />
            </button>
          </form>
          <p className="auth-switch">Already part of the crowd? <Link to="/login">Sign in</Link></p>
        </section>
      </div>
    </div>
  )
}
