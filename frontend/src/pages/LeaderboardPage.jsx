import { ArrowLeft, Medal, Trophy } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client.js'
import { matchApi, predictionApi } from '../api/services.js'
import LoadingState from '../components/LoadingState.jsx'
import Notice from '../components/Notice.jsx'
import PageHeading from '../components/PageHeading.jsx'

export default function LeaderboardPage() {
  const { id } = useParams()
  const [match, setMatch] = useState(null)
  const [entries, setEntries] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([matchApi.list(), predictionApi.leaderboard(id)])
      .then(([matches, leaderboard]) => {
        const found = matches.find((item) => item.id === id)
        if (!found) throw new Error('This match could not be found.')
        if (active) {
          setMatch(found)
          setEntries(leaderboard)
        }
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Could not load the leaderboard.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [id])

  if (loading) return <LoadingState label="Loading fan rankings…" />
  if (error) return <Notice type="error">{error}</Notice>

  const leaders = entries.slice(0, 3)

  return (
    <div className="page-stack leaderboard-page">
      <Link className="back-link" to={`/matches/${encodeURIComponent(id)}`}><ArrowLeft size={15} /> Match centre</Link>
      <PageHeading
        eyebrow="FAN POWER"
        title="Match leaderboard"
        description={match ? `${match.homeTeam} vs ${match.awayTeam} · Predictions that hit the mark.` : 'Ranked by earned prediction points.'}
        action={<span className="leaderboard-total"><Trophy size={15} /> {entries.length} {entries.length === 1 ? 'fan' : 'fans'}</span>}
      />

      {entries.length ? (
        <>
          <section className="leader-podium" aria-label="Top three fans">
            {leaders.map((entry) => (
              <article className={`podium-card podium-${entry.rank === 1 ? 'first' : entry.rank === 2 ? 'second' : 'third'}`} key={entry.userId}>
                <span className="podium-medal">{entry.rank === 1 ? <Trophy size={18} /> : <Medal size={18} />}</span>
                <span className="podium-rank">#{entry.rank}</span>
                <span className="podium-avatar">{entry.username?.slice(0, 1).toUpperCase()}</span>
                <strong>{entry.username}</strong>
                <span className="podium-points">{entry.points}<small> pts</small></span>
              </article>
            ))}
          </section>

          <section className="panel leaderboard-table-panel">
            <div className="panel-heading">
              <div><span className="eyebrow">THE FULL FIELD</span><h2>All fans</h2></div>
              <span className="table-caption">RANK · FAN · POINTS</span>
            </div>
            <div className="leaderboard-table">
              {entries.map((entry) => (
                <div className={`leaderboard-row${entry.rank === 1 ? ' is-leading' : ''}`} key={entry.userId}>
                  <span className="leaderboard-rank">{String(entry.rank).padStart(2, '0')}</span>
                  <span className="leaderboard-avatar">{entry.username?.slice(0, 1).toUpperCase()}</span>
                  <strong>{entry.username}</strong>
                  <span className="leaderboard-points">{entry.points}<small> pts</small></span>
                </div>
              ))}
            </div>
          </section>
        </>
      ) : (
        <div className="empty-state leaderboard-empty">
          <Trophy size={28} />
          <h2>No rankings yet</h2>
          <p>Fan points appear here after predictions are scored.</p>
          <Link className="button button-primary" to={`/matches/${encodeURIComponent(id)}/predictions`}>Make a prediction</Link>
        </div>
      )}
    </div>
  )
}
