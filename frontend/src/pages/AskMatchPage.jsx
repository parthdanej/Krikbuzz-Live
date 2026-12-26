import { ArrowLeft, ArrowUpRight, Bot, ChevronRight, Send, Sparkles } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client.js'
import { askApi } from '../api/services.js'
import Notice from '../components/Notice.jsx'
import PageHeading from '../components/PageHeading.jsx'

const suggestedQuestions = [
  'Who is the top scorer?',
  'How many total runs?',
  'How many wickets have fallen?',
  'How many overs have been bowled?',
]

export default function AskMatchPage() {
  const { id } = useParams()
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState(null)
  const [error, setError] = useState('')
  const [asking, setAsking] = useState(false)
  const [history, setHistory] = useState([])

  const ask = async (text) => {
    const value = text.trim()
    if (!value || asking) return
    setQuestion(value)
    setError('')
    setAnswer(null)
    setAsking(true)
    try {
      const result = await askApi.ask(id, value)
      setAnswer(result)
      setHistory((current) => [{ question: value, answer: result.answer, key: Date.now() }, ...current])
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'The question could not be answered.'))
    } finally {
      setAsking(false)
    }
  }

  const submit = (event) => {
    event.preventDefault()
    ask(question)
  }

  return (
    <div className="page-stack ask-page">
      <Link className="back-link" to={`/matches/${encodeURIComponent(id)}`}><ArrowLeft size={15} /> Match centre</Link>
      <PageHeading
        eyebrow="MATCH INTELLIGENCE"
        title="Ask the Match"
        description="Ask about the score. Answers come from verified match deliveries, never guesses."
      />

      <div className="ask-layout">
        <section className="ask-main">
          <div className="ask-hero-card">
            <span className="ask-orb"><Bot size={27} /></span>
            <div>
              <span className="eyebrow">YOUR MATCHDAY ASSISTANT</span>
              <h2>Curious about the game?</h2>
              <p>Try a question about runs, wickets, overs or the top scorer.</p>
            </div>
            <Sparkles className="ask-sparkle" size={19} />
          </div>

          <form className="ask-form panel" onSubmit={submit}>
            <label htmlFor="match-question" className="field-label">Your question</label>
            <div className="ask-input-wrap">
              <input
                id="match-question"
                maxLength="500"
                value={question}
                onChange={(event) => setQuestion(event.target.value)}
                placeholder="e.g. Who has scored the most runs?"
                disabled={asking}
              />
              <button className="ask-submit-button" type="submit" disabled={!question.trim() || asking} aria-label="Ask question">
                <Send size={17} />
              </button>
            </div>
            <div className="ask-form-footer"><span>Up to 500 characters</span><span>{question.length}/500</span></div>
          </form>

          {error && <Notice type="error">{error}</Notice>}
          {asking && <div className="answer-loading"><span className="ask-pulse" /><span>Checking the match data…</span></div>}
          {answer && (
            <article className="answer-card" aria-live="polite">
              <div className="answer-heading"><span className="answer-icon"><Bot size={17} /></span><span><strong>Match answer</strong><small>Verified against stored deliveries</small></span><Sparkles size={15} /></div>
              <p className="answer-question">“{question}”</p>
              <p className="answer-text">{answer.answer}</p>
            </article>
          )}

          {history.length > 0 && (
            <section className="ask-history">
              <div className="panel-heading"><div><span className="eyebrow">THIS SESSION</span><h2>Recent questions</h2></div></div>
              {history.map((item) => (
                <button className="history-item" key={item.key} type="button" onClick={() => {
                  setQuestion(item.question)
                  setAnswer({ answer: item.answer })
                }}>
                  <span><strong>{item.question}</strong><small>{item.answer}</small></span><ArrowUpRight size={16} />
                </button>
              ))}
            </section>
          )}
        </section>

        <aside className="ask-aside panel">
          <span className="eyebrow">TRY ASKING</span>
          <h3>Quick questions</h3>
          <div className="suggestion-list">
            {suggestedQuestions.map((item) => (
              <button className="suggestion-button" key={item} type="button" onClick={() => ask(item)} disabled={asking}>
                <span>{item}</span><ChevronRight size={16} />
              </button>
            ))}
          </div>
          <div className="grounded-note"><span className="grounded-check"><Sparkles size={13} /></span><p>Answers are built from match data stored by Krikbuzz. If the data can't answer it, we'll say so.</p></div>
        </aside>
      </div>
    </div>
  )
}
