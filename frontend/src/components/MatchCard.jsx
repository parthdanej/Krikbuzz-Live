import { ArrowUpRight, Radio } from 'lucide-react'
import { Link } from 'react-router-dom'
import { formatRunRate } from '../utils/cricket.js'

export default function MatchCard({ match }) {
  const isLive = match.status === 'LIVE'
  return (
    <article className="match-card">
      <div className="match-card-head">
        <span className={`match-status${isLive ? ' match-status-live' : ''}`}>
          {isLive ? <Radio size={13} /> : <span className="status-dot" />}
          {isLive ? 'LIVE NOW' : match.status}
        </span>
        <span className="match-innings">INNINGS {match.innings}</span>
      </div>
      <div className="match-card-teams">
        <div className="team-line">
          <span className="team-monogram">{match.homeTeam?.slice(0, 1)}</span>
          <strong>{match.homeTeam}</strong>
          {match.battingTeam === match.homeTeam && <span className="batting-label">BATTING</span>}
        </div>
        <div className="team-line">
          <span className="team-monogram team-monogram-alt">{match.awayTeam?.slice(0, 1)}</span>
          <strong>{match.awayTeam}</strong>
          {match.battingTeam === match.awayTeam && <span className="batting-label">BATTING</span>}
        </div>
      </div>
      <div className="match-card-score">
        <strong>{match.runs}<span>/{match.wickets}</span></strong>
        <span>{match.overs} overs <i>·</i> RR {formatRunRate(match.runRate)}</span>
      </div>
      <Link to={`/matches/${encodeURIComponent(match.id)}`} className="match-card-link">
        Open match centre <ArrowUpRight size={16} />
      </Link>
    </article>
  )
}
