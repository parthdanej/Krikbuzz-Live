import { Activity, ArrowRight, Bot, MessageCircle, ShieldCheck, Sparkles, Trophy } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/client.js'
import { matchApi } from '../api/services.js'
import MatchCard from '../components/MatchCard.jsx'
import Notice from '../components/Notice.jsx'
import PageHeading from '../components/PageHeading.jsx'
import { useAuth } from '../context/useAuth.js'

const features = [
  { icon: Activity, title: 'Every ball, live', detail: 'Follow the score and commentary as it happens.' },
  { icon: Trophy, title: 'Call the over', detail: 'Make your prediction before the next over begins.' },
  { icon: Bot, title: 'Ask the Match', detail: 'Get answers grounded in real match statistics.' },
]

export default function HomePage() {
  const [matches, setMatches] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const { user, isAuthenticated } = useAuth()

  useEffect(() => {
    let active = true
    matchApi.list()
      .then((data) => {
        if (active) setMatches(data)
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Could not load matches.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  const liveCount = matches.filter((match) => match.status === 'LIVE').length
  const featuredMatch = matches.find((match) => match.status === 'LIVE') || matches[0]

  return (
    <div className="home-page">
      <section className="welcome-hero">
        <div className="hero-glow" aria-hidden="true" />
        <div className="hero-copy">
          <span className="hero-kicker"><Sparkles size={14} /> THE MATCHDAY EXPERIENCE</span>
          <h1>Feel every<br /><em>moment.</em></h1>
          <p>Live cricket, bold predictions, and a community that lives for the game.</p>
          <div className="hero-actions">
            <Link className="button button-primary" to={featuredMatch ? `/matches/${encodeURIComponent(featuredMatch.id)}` : '#matches'}>
              Explore live matches <ArrowRight size={17} />
            </Link>
            {!isAuthenticated && <Link className="button button-quiet" to="/signup">Create your fan account</Link>}
          </div>
          {isAuthenticated && <p className="welcome-back">Welcome back, {user.username}. Your matchday starts here.</p>}
        </div>
        <div className="hero-art" aria-hidden="true">
          <div className="hero-ball"><span /></div>
          <div className="hero-stadium-lines" />
          <span className="hero-stat hero-stat-top"><strong>LIVE</strong><small>Every ball</small></span>
          <span className="hero-stat hero-stat-bottom"><strong>01</strong><small>Match centre</small></span>
        </div>
        <div className="hero-foot">
          <span><span className="hero-live-pulse" /> {loading ? 'Checking the live feed' : `${liveCount} live ${liveCount === 1 ? 'match' : 'matches'}`}</span>
          <span>REAL SCORES. REAL FANS.</span>
        </div>
      </section>

      <section className="section-block" id="matches">
        <PageHeading
          eyebrow="ON THE FIELD"
          title="Match centre"
          description="Scores and match details are streamed from the live service."
          action={<Link className="text-link" to="/matches/demo">Open demo match <ArrowRight size={15} /></Link>}
        />
        {error && <Notice type="error">{error}</Notice>}
        {loading ? (
          <div className="match-skeleton-grid" aria-label="Loading matches">
            <div className="skeleton-card" />
            <div className="skeleton-card" />
          </div>
        ) : matches.length ? (
          <div className="match-grid">
            {matches.map((match) => <MatchCard key={match.id} match={match} />)}
          </div>
        ) : (
          <div className="empty-state">
            <Activity size={25} />
            <h3>No matches are available</h3>
            <p>When the service publishes a match, it will appear here.</p>
          </div>
        )}
      </section>

      <section className="feature-strip" aria-label="Krikbuzz features">
        {features.map(({ icon: Icon, title, detail }) => (
          <article className="feature-item" key={title}>
            <span className="feature-icon"><Icon size={18} /></span>
            <div><h3>{title}</h3><p>{detail}</p></div>
          </article>
        ))}
      </section>

      <section className="community-callout">
        <div className="community-icon"><MessageCircle size={20} /></div>
        <div>
          <span className="eyebrow">MORE THAN A SCORE</span>
          <h2>Find your people in the stands.</h2>
          <p>Join the live fan chat and celebrate every boundary together.</p>
        </div>
        <ShieldCheck className="community-shield" size={27} />
      </section>
    </div>
  )
}
