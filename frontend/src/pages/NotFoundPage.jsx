import { ArrowLeft, CircleHelp } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <section className="empty-state not-found">
      <CircleHelp size={28} />
      <span className="eyebrow">OUT OF PLAY</span>
      <h1>We can’t find that page.</h1>
      <p>The link may be out of date. Head back to the match centre.</p>
      <Link className="button button-primary" to="/"><ArrowLeft size={16} /> Back home</Link>
    </section>
  )
}
