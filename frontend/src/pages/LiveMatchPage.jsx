import { ArrowRight, Bot, ChevronRight, CircleDot, MessageCircle, Radio, Sparkles, Trophy, Zap } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import ConnectionBadge from '../components/ConnectionBadge.jsx'
import LoadingState from '../components/LoadingState.jsx'
import Notice from '../components/Notice.jsx'
import Scoreboard from '../components/Scoreboard.jsx'
import useLiveMatch from '../hooks/useLiveMatch.js'

function deliveryLabel(ball) {
  if (ball.wicket) return 'W'
  const total = ball.runsScored + ball.extras
  return ball.extras ? `${total}+` : String(total)
}

export default function LiveMatchPage() {
  const { id } = useParams()
  const { match, deliveries, aiSequences, connection, loading, error, scoreError } = useLiveMatch(id)

  if (loading) return <LoadingState label="Loading the live score…" />
  if (error || !match) {
    return (
      <div className="page-stack">
        <Notice type="error">{error || 'Match data is unavailable.'}</Notice>
        <Link className="text-link" to="/">Back to matches</Link>
      </div>
    )
  }

  const currentInnings = deliveries.filter((ball) => ball.innings === match.innings)
  const currentOverNumber = currentInnings.length
    ? Math.max(...currentInnings.map((ball) => ball.over))
    : 0
  const currentOver = currentInnings
    .filter((ball) => ball.over === currentOverNumber)
    .sort((a, b) => a.sequence - b.sequence)
  const recentDeliveries = [...deliveries].reverse().slice(0, 9)

  return (
    <div className="page-stack live-match-page">
      <div className="match-page-title">
        <div>
          <div className="eyebrow match-eyebrow"><Radio size={13} /> MATCH CENTRE</div>
          <h1>{match.homeTeam} <span>vs</span> {match.awayTeam}</h1>
          <p>Every delivery, score update and moment from the middle.</p>
        </div>
        <div className="match-live-state">
          <span className={`live-status-pill${match.status === 'LIVE' ? ' is-live' : ''}`}>
            <span /> {match.status === 'LIVE' ? 'LIVE MATCH' : match.status}
          </span>
          <ConnectionBadge status={connection} />
        </div>
      </div>

      <Scoreboard match={match} />
      {scoreError && <Notice type="error">{scoreError}</Notice>}

      <div className="match-action-row" aria-label="Match features">
        <Link to={`/matches/${encodeURIComponent(id)}/predictions`} className="match-action-card">
          <span className="match-action-icon"><Trophy size={18} /></span>
          <span><strong>Predict the next over</strong><small>Pick your runs bucket</small></span>
          <ChevronRight size={17} />
        </Link>
        <Link to={`/matches/${encodeURIComponent(id)}/leaderboard`} className="match-action-card">
          <span className="match-action-icon"><Zap size={18} /></span>
          <span><strong>Fan leaderboard</strong><small>See who's calling it right</small></span>
          <ChevronRight size={17} />
        </Link>
        <Link to={`/matches/${encodeURIComponent(id)}/ask`} className="match-action-card">
          <span className="match-action-icon"><Bot size={18} /></span>
          <span><strong>Ask the Match</strong><small>Get a stats-grounded answer</small></span>
          <ChevronRight size={17} />
        </Link>
      </div>

      <div className="live-content-grid">
        <section className="panel current-over-panel">
          <div className="panel-heading">
            <div>
              <span className="eyebrow">AT THE CREASE</span>
              <h2>Current over <span className="current-over-number">{currentOverNumber + 1}</span></h2>
            </div>
            <span className="innings-chip">INNINGS {match.innings}</span>
          </div>
          <div className="over-delivery-row" aria-label="Deliveries in current over">
            {currentOver.length ? currentOver.map((ball) => (
              <span
                className={`over-ball${ball.wicket ? ' over-ball-wicket' : ''}${ball.runsScored + ball.extras >= 4 ? ' over-ball-boundary' : ''}`}
                key={ball.sequence}
                title={`Ball ${ball.ball}: ${ball.commentary || 'delivery'}`}
              >
                {deliveryLabel(ball)}
              </span>
            )) : <span className="muted-copy">Waiting for the first delivery.</span>}
            <CircleDot className="over-live-icon" size={17} aria-label="Live over" />
          </div>
          <div className="over-context">
            <span>{currentOver.length} {currentOver.length === 1 ? 'delivery' : 'deliveries'} recorded</span>
            <span>{match.battingTeam} batting</span>
          </div>
          <Link className="panel-inline-link" to={`/matches/${encodeURIComponent(id)}/predictions`}>
            Call the next over <ArrowRight size={15} />
          </Link>
        </section>

        <section className="panel commentary-panel">
          <div className="panel-heading">
            <div>
              <span className="eyebrow">FROM THE MIDDLE</span>
              <h2>Ball-by-ball</h2>
            </div>
            <span className="commentary-live"><span /> LIVE</span>
          </div>
          {recentDeliveries.length ? (
            <div className="commentary-list" aria-live="polite">
              {recentDeliveries.map((ball) => (
                <article className="commentary-item" key={ball.sequence}>
                  <span className={`commentary-run${ball.wicket ? ' is-wicket' : ''}`}>{deliveryLabel(ball)}</span>
                  <div className="commentary-copy">
                    <span className="commentary-over">Over {ball.over + 1} · Ball {ball.ball}</span>
                    <p>{ball.commentary || 'Commentary is unavailable for this delivery.'}</p>
                  </div>
                  {aiSequences.has(ball.sequence) && (
                    <span className="ai-tag"><Sparkles size={11} /> AI</span>
                  )}
                </article>
              ))}
            </div>
          ) : (
            <div className="empty-inline"><Radio size={19} /><span>Commentary will appear as the match is played.</span></div>
          )}
          <div className="commentary-footnote"><Sparkles size={13} /> AI commentary appears here when ready.</div>
        </section>
      </div>

      <Link to={`/matches/${encodeURIComponent(id)}/chat`} className="fan-chat-banner">
        <span className="fan-chat-icon"><MessageCircle size={20} /></span>
        <span><strong>The crowd is talking</strong><small>Join fans in the live match chat</small></span>
        <ArrowRight size={18} />
      </Link>
    </div>
  )
}
