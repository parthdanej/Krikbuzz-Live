import { ArrowLeft, ArrowRight, Check, LockKeyhole, Sparkles, Trophy } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client.js'
import { matchApi, predictionApi } from '../api/services.js'
import LoadingState from '../components/LoadingState.jsx'
import Notice from '../components/Notice.jsx'
import PageHeading from '../components/PageHeading.jsx'
import { predictionBuckets } from '../utils/cricket.js'

export default function PredictionsPage() {
  const { id } = useParams()
  const [match, setMatch] = useState(null)
  const [selected, setSelected] = useState('')
  const [prediction, setPrediction] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    let active = true
    matchApi.list()
      .then((matches) => {
        const found = matches.find((item) => item.id === id)
        if (!found) throw new Error('This match could not be found.')
        if (active) setMatch(found)
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Could not load match data.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [id])

  const submit = async (event) => {
    event.preventDefault()
    if (!selected) return
    setError('')
    setSubmitting(true)
    try {
      setPrediction(await predictionApi.submit(id, selected))
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Your prediction could not be submitted.'))
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) return <LoadingState label="Loading prediction details…" />
  if (!match) return <Notice type="error">{error || 'Match data is unavailable.'}</Notice>

  return (
    <div className="page-stack">
      <Link className="back-link" to={`/matches/${encodeURIComponent(id)}`}><ArrowLeft size={15} /> Match centre</Link>
      <PageHeading
        eyebrow="YOUR CALL"
        title="Predict the next over"
        description={`Choose how many runs ${match.battingTeam} will score in their next over.`}
      />

      <div className="prediction-layout">
        <section className="panel prediction-form-panel">
          <div className="prediction-match-strip">
            <span className="prediction-match-mark">{match.homeTeam?.slice(0, 1)}</span>
            <span><strong>{match.homeTeam} vs {match.awayTeam}</strong><small>Innings {match.innings} · {match.battingTeam} batting</small></span>
            <Trophy size={19} />
          </div>
          {error && <Notice type="error">{error}</Notice>}

          {prediction ? (
            <div className="prediction-success">
              <span className="success-check"><Check size={23} /></span>
              <span className="eyebrow">PREDICTION LOCKED IN</span>
              <h2>{prediction.runsBucket} runs</h2>
              <p>Prediction saved for innings {prediction.innings}, over {prediction.over}.</p>
              <Link to={`/matches/${encodeURIComponent(id)}/leaderboard`} className="button button-outline">
                View leaderboard <ArrowRight size={16} />
              </Link>
            </div>
          ) : (
            <form onSubmit={submit}>
              <fieldset className="bucket-fieldset">
                <legend>How many runs in the next over?</legend>
                <div className="bucket-options">
                  {predictionBuckets.map((bucket, index) => (
                    <label className={`bucket-option${selected === bucket.value ? ' selected' : ''}`} key={bucket.value}>
                      <input
                        type="radio"
                        name="runsBucket"
                        value={bucket.value}
                        checked={selected === bucket.value}
                        onChange={() => setSelected(bucket.value)}
                      />
                      <span className="bucket-index">0{index + 1}</span>
                      <strong>{bucket.label}</strong>
                      <small>{bucket.hint}</small>
                      <span className="bucket-selected"><Check size={14} /></span>
                    </label>
                  ))}
                </div>
              </fieldset>
              <div className="prediction-rules">
                <Sparkles size={16} />
                <span>10 points for an exact call · 3 for an adjacent bucket</span>
              </div>
              <button className="button button-primary button-wide" type="submit" disabled={!selected || submitting}>
                {submitting ? 'Submitting…' : 'Lock in prediction'} <ArrowRight size={17} />
              </button>
              <p className="prediction-lock-note"><LockKeyhole size={13} /> Predictions close when the over begins. One call per over.</p>
            </form>
          )}
        </section>

        <aside className="prediction-aside">
          <div className="prediction-points-card">
            <span className="eyebrow">HOW SCORING WORKS</span>
            <h2>Make the right call.</h2>
            <div className="points-row"><span className="points-number">10</span><span><strong>Exact bucket</strong><small>Your prediction matches the over total.</small></span></div>
            <div className="points-row"><span className="points-number points-adjacent">03</span><span><strong>One bucket away</strong><small>An adjacent result still earns points.</small></span></div>
            <div className="points-row"><span className="points-number points-zero">00</span><span><strong>Otherwise</strong><small>No points for a non-adjacent call.</small></span></div>
          </div>
          <Link to={`/matches/${encodeURIComponent(id)}/leaderboard`} className="aside-link-card">
            <span className="aside-link-icon"><Trophy size={17} /></span>
            <span><strong>See fan rankings</strong><small>Check the match leaderboard</small></span>
            <ArrowRight size={16} />
          </Link>
        </aside>
      </div>
    </div>
  )
}
