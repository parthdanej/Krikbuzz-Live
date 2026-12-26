import { ArrowLeft, MessageCircle, Send, ShieldCheck } from 'lucide-react'
import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getErrorMessage } from '../api/client.js'
import { chatApi, matchApi } from '../api/services.js'
import ConnectionBadge from '../components/ConnectionBadge.jsx'
import LoadingState from '../components/LoadingState.jsx'
import Notice from '../components/Notice.jsx'
import useMatchSocket from '../hooks/useMatchSocket.js'

function addUniqueMessage(messages, incoming) {
  if (!incoming?.id || messages.some((message) => message.id === incoming.id)) return messages
  return [...messages, incoming].sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt))
}

function timeLabel(value) {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? ''
    : new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' }).format(date)
}

export default function ChatPage() {
  const { id } = useParams()
  const [match, setMatch] = useState(null)
  const [initialSequence, setInitialSequence] = useState(null)
  const [messages, setMessages] = useState([])
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const endOfMessages = useRef(null)

  useEffect(() => {
    let active = true
    matchApi.list()
      .then((matches) => {
        const found = matches.find((item) => item.id === id)
        if (!found) throw new Error('This match could not be found.')
        if (active) {
          setMatch(found)
          setInitialSequence(found.lastSequence)
        }
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Could not load this match.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [id])

  const onEvent = useCallback((event) => {
    if (event.type === 'chat' && event.message) {
      setMessages((current) => addUniqueMessage(current, event.message))
    }
  }, [])
  const connection = useMatchSocket(id, initialSequence ?? 0, initialSequence !== null, onEvent)

  useEffect(() => {
    endOfMessages.current?.scrollIntoView({ behavior: 'smooth', block: 'end' })
  }, [messages])

  const submit = async (event) => {
    event.preventDefault()
    const text = message.trim()
    if (!text || sending) return
    setError('')
    setSending(true)
    try {
      const saved = await chatApi.send(id, text)
      setMessages((current) => addUniqueMessage(current, saved))
      setMessage('')
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Your message could not be sent.'))
    } finally {
      setSending(false)
    }
  }

  if (loading) return <LoadingState label="Joining the fan chat…" />
  if (!match) return <Notice type="error">{error || 'Match data is unavailable.'}</Notice>

  return (
    <div className="page-stack">
      <Link className="back-link" to={`/matches/${encodeURIComponent(id)}`}><ArrowLeft size={15} /> Match centre</Link>
      <div className="chat-page-heading">
        <div>
          <span className="eyebrow"><MessageCircle size={13} /> THE FAN STAND</span>
          <h1>Matchday chat</h1>
          <p>{match.homeTeam} vs {match.awayTeam} · Keep it about the game.</p>
        </div>
        <ConnectionBadge status={connection} />
      </div>

      <section className="chat-panel panel">
        <div className="chat-panel-top">
          <div className="chat-room-title"><span className="chat-room-dot" /><span><strong>Live fan room</strong><small>Messages are moderated before they go live</small></span></div>
          <span className="chat-count"><MessageCircle size={14} /> {messages.length} live</span>
        </div>

        {error && <Notice type="error" className="chat-notice">{error}</Notice>}
        <div className="chat-message-list" aria-live="polite" aria-label="Live chat messages">
          {!messages.length && (
            <div className="chat-empty">
              <span className="chat-empty-icon"><MessageCircle size={21} /></span>
              <strong>You're early to the stand.</strong>
              <p>New messages will appear here. The current API streams live chat but does not provide chat history.</p>
            </div>
          )}
          {messages.map((item) => (
            <article className="chat-message" key={item.id}>
              <span className="chat-avatar">{item.username?.slice(0, 1).toUpperCase() || 'F'}</span>
              <div className="chat-message-content">
                <div className="chat-message-meta"><strong>{item.username}</strong><time dateTime={item.createdAt}>{timeLabel(item.createdAt)}</time></div>
                <p>{item.message}</p>
              </div>
            </article>
          ))}
          <div ref={endOfMessages} />
        </div>

        <form className="chat-compose" onSubmit={submit}>
          <label className="sr-only" htmlFor="chat-message">Write a message</label>
          <textarea
            id="chat-message"
            rows="1"
            maxLength="500"
            value={message}
            onChange={(event) => setMessage(event.target.value)}
            placeholder="Share your match take…"
            disabled={sending}
          />
          <span className="chat-char-count">{message.length}/500</span>
          <button className="button button-primary send-button" type="submit" disabled={!message.trim() || sending} aria-label="Send message">
            <Send size={17} /> <span>{sending ? 'Sending' : 'Send'}</span>
          </button>
        </form>
        <div className="chat-safety"><ShieldCheck size={14} /> Be a good sport. Every message is checked before delivery.</div>
      </section>
    </div>
  )
}
