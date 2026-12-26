import { Activity, Check, CircleAlert, Play, ShieldCheck } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { getErrorMessage } from '../api/client.js'
import { matchApi } from '../api/services.js'
import LoadingState from '../components/LoadingState.jsx'
import Notice from '../components/Notice.jsx'
import PageHeading from '../components/PageHeading.jsx'
import { formatRunRate } from '../utils/cricket.js'

export default function AdminPage() {
  const [matches, setMatches] = useState([])
  const [loading, setLoading] = useState(true)
  const [updating, setUpdating] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const load = useCallback(async () => {
    try {
      setMatches(await matchApi.list())
      setError('')
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not load match operations.'))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    matchApi.list()
      .then((data) => {
        if (active) {
          setMatches(data)
          setError('')
        }
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Could not load match operations.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  const enableSimulation = async (matchId) => {
    setUpdating(matchId)
    setError('')
    setNotice('')
    try {
      const updated = await matchApi.enableSimulation(matchId)
      setMatches((current) => current.map((match) => match.id === matchId ? updated : match))
      setNotice(`Simulation enabled for ${updated.homeTeam} vs ${updated.awayTeam}.`)
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Simulation could not be enabled.'))
    } finally {
      setUpdating('')
    }
  }

  if (loading) return <LoadingState label="Loading admin console…" />

  return (
    <div className="page-stack admin-page">
      <PageHeading
        eyebrow="CONTROL ROOM"
        title="Admin dashboard"
        description="Monitor live match state and manage the controls available to administrators."
        action={<span className="admin-access-pill"><ShieldCheck size={15} /> ADMIN ACCESS</span>}
      />
      {error && <Notice type="error">{error}</Notice>}
      {notice && <Notice type="success">{notice}</Notice>}

      <section className="admin-overview-grid">
        <article className="admin-overview-card"><span className="overview-icon"><Activity size={18} /></span><span className="eyebrow">PUBLISHED MATCHES</span><strong>{matches.length}</strong><small>Read from the live match API</small></article>
        <article className="admin-overview-card"><span className="overview-icon overview-icon-green"><Play size={18} /></span><span className="eyebrow">SIMULATIONS ON</span><strong>{matches.filter((match) => match.simulationEnabled).length}</strong><small>Configured to generate deliveries</small></article>
        <article className="admin-overview-card"><span className="overview-icon overview-icon-orange"><CircleAlert size={18} /></span><span className="eyebrow">NEEDS ATTENTION</span><strong>{matches.filter((match) => match.status !== 'LIVE').length}</strong><small>Matches not currently marked live</small></article>
      </section>

      <section className="panel admin-match-panel">
        <div className="panel-heading">
          <div><span className="eyebrow">MATCH OPERATIONS</span><h2>Live match controls</h2></div>
          <button className="button button-quiet button-small" type="button" onClick={load}>Refresh</button>
        </div>
        {matches.length ? (
          <div className="admin-match-list">
            {matches.map((match) => (
              <article className="admin-match-row" key={match.id}>
                <span className="admin-match-avatar">{match.homeTeam?.slice(0, 1)}</span>
                <div className="admin-match-info">
                  <strong>{match.homeTeam} <span>vs</span> {match.awayTeam}</strong>
                  <small>{match.runs}/{match.wickets} · {match.overs} overs · RR {formatRunRate(match.runRate)}</small>
                </div>
                <span className={`admin-match-status${match.simulationEnabled ? ' enabled' : ''}`}>
                  {match.simulationEnabled ? <><Check size={14} /> Simulation on</> : 'Simulation off'}
                </span>
                <button
                  type="button"
                  className={`button button-small ${match.simulationEnabled ? 'button-quiet' : 'button-primary'}`}
                  onClick={() => enableSimulation(match.id)}
                  disabled={match.simulationEnabled || updating === match.id}
                >
                  {updating === match.id ? 'Starting…' : match.simulationEnabled ? 'Enabled' : <><Play size={14} /> Enable</>}
                </button>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state"><Activity size={25} /><h3>No matches to manage</h3><p>Match operations will appear here when the API publishes a match.</p></div>
        )}
      </section>
      <p className="admin-footnote">Controls reflect the existing API. Simulation can be enabled here; stop and match-creation controls are not exposed by the current backend.</p>
    </div>
  )
}
