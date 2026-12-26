import { Gauge, Trophy } from 'lucide-react'
import { formatRunRate } from '../utils/cricket.js'

export default function Scoreboard({ match }) {
  return (
    <section className="scoreboard-card" aria-label="Current match score">
      <div className="scoreboard-topline">
        <span className="scoreboard-chip"><Trophy size={13} /> {match.battingTeam} batting</span>
        <span className="scoreboard-innings">INNINGS {match.innings}</span>
      </div>
      <div className="scoreboard-main">
        <div className="scoreboard-team">
          <span className="team-crest">{match.homeTeam?.slice(0, 1)}</span>
          <span>{match.homeTeam}</span>
        </div>
        <div className="scoreboard-score">
          <strong>{match.runs}<span>/{match.wickets}</span></strong>
          <span className="scoreboard-overs">{match.overs} <small>OVERS</small></span>
        </div>
        <div className="scoreboard-team scoreboard-team-away">
          <span className="team-crest team-crest-away">{match.awayTeam?.slice(0, 1)}</span>
          <span>{match.awayTeam}</span>
        </div>
      </div>
      <div className="scoreboard-bottom">
        <span><Gauge size={15} /> Run rate <strong>{formatRunRate(match.runRate)}</strong></span>
        <span className="scoreboard-sequence">BALL {match.lastSequence}</span>
      </div>
    </section>
  )
}
