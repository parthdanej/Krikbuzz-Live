import { Activity, Bot, House, LogOut, MessageCircle, Shield, Trophy, UserRound } from 'lucide-react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/useAuth.js'

function initials(name = '') {
  return name.trim().split(/\s+/).slice(0, 2).map((part) => part[0]?.toUpperCase()).join('') || 'K'
}

export default function AppShell() {
  const { user, isAuthenticated, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const currentMatchId = location.pathname.match(/^\/matches\/([^/]+)/)?.[1] || 'demo'

  const mainLinks = [
    { to: '/', label: 'Home', icon: House, end: true },
    { to: `/matches/${currentMatchId}`, label: 'Live match', icon: Activity },
    { to: `/matches/${currentMatchId}/predictions`, label: 'Predictions', icon: Trophy },
    { to: `/matches/${currentMatchId}/leaderboard`, label: 'Leaderboard', icon: Trophy },
    { to: `/matches/${currentMatchId}/chat`, label: 'Fan chat', icon: MessageCircle },
    { to: `/matches/${currentMatchId}/ask`, label: 'Ask the Match', icon: Bot },
  ]

  const signOut = () => {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="app-shell">
      <aside className="sidebar" aria-label="Main navigation">
        <NavLink className="brand-lockup" to="/" aria-label="Krikbuzz home">
          <span className="brand-mark">K<span>.</span></span>
          <span className="brand-copy">
            <strong>krikbuzz</strong>
            <small>LIVE CRICKET</small>
          </span>
        </NavLink>

        <div className="nav-section-label">YOUR ARENA</div>
        <nav className="primary-nav">
          {mainLinks.map(({ to, label, icon: Icon, end }) => (
            <NavLink key={label} to={to} end={end} className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
              <Icon size={18} strokeWidth={1.8} aria-hidden="true" />
              <span>{label}</span>
              {label === 'Live match' && <span className="nav-live-dot" aria-label="Live" />}
            </NavLink>
          ))}
          {user?.role === 'ADMIN' && (
            <NavLink to="/admin" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
              <Shield size={18} strokeWidth={1.8} aria-hidden="true" />
              <span>Admin console</span>
            </NavLink>
          )}
        </nav>

        <div className="sidebar-footer">
          <div className="sidebar-live-card">
            <span className="live-orbit"><Activity size={15} /></span>
            <div>
              <strong>Every ball matters.</strong>
              <small>Stay in the game.</small>
            </div>
          </div>
          {isAuthenticated ? (
            <div className="profile-row">
              <span className="profile-avatar">{initials(user.username)}</span>
              <span className="profile-details">
                <strong>{user.username}</strong>
                <small>{user.role === 'ADMIN' ? 'Administrator' : 'Fan account'}</small>
              </span>
              <button className="icon-button signout-button" type="button" onClick={signOut} aria-label="Sign out">
                <LogOut size={17} />
              </button>
            </div>
          ) : (
            <NavLink to="/login" className="sidebar-signin">
              <UserRound size={17} /> Sign in to your account
            </NavLink>
          )}
        </div>
      </aside>

      <div className="main-column">
        <header className="topbar">
          <div className="topbar-caption">
            <span className="topbar-eyebrow">YOUR MATCHDAY, UPGRADED</span>
            <span className="topbar-title">The game, in real time.</span>
          </div>
          <div className="topbar-actions">
            <span className="topbar-live"><span /> LIVE CENTRE</span>
            {isAuthenticated ? (
              <button className="topbar-user" type="button" onClick={signOut} title="Sign out">
                <span className="profile-avatar small">{initials(user.username)}</span>
                <span>{user.username}</span>
              </button>
            ) : (
              <NavLink className="button button-outline button-small" to="/login">Sign in</NavLink>
            )}
          </div>
        </header>

        <main className="page-content">
          <Outlet />
        </main>

        <nav className="mobile-nav" aria-label="Mobile navigation">
          <NavLink to="/" end className={({ isActive }) => `mobile-nav-link${isActive ? ' is-active' : ''}`}>
            <House size={19} /><span>Home</span>
          </NavLink>
          <NavLink to={`/matches/${currentMatchId}`} className={({ isActive }) => `mobile-nav-link${isActive ? ' is-active' : ''}`}>
            <Activity size={19} /><span>Live</span>
          </NavLink>
          <NavLink to={`/matches/${currentMatchId}/leaderboard`} className={({ isActive }) => `mobile-nav-link${isActive ? ' is-active' : ''}`}>
            <Trophy size={19} /><span>Ranks</span>
          </NavLink>
          <NavLink to={`/matches/${currentMatchId}/chat`} className={({ isActive }) => `mobile-nav-link${isActive ? ' is-active' : ''}`}>
            <MessageCircle size={19} /><span>Chat</span>
          </NavLink>
          <NavLink to={`/matches/${currentMatchId}/ask`} className={({ isActive }) => `mobile-nav-link${isActive ? ' is-active' : ''}`}>
            <Bot size={19} /><span>Ask AI</span>
          </NavLink>
        </nav>
      </div>
    </div>
  )
}
