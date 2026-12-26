import { LoaderCircle } from 'lucide-react'

export default function LoadingState({ label = 'Loading live match data…' }) {
  return (
    <div className="loading-state" role="status" aria-live="polite">
      <LoaderCircle className="spin" size={22} />
      <span>{label}</span>
    </div>
  )
}
