import { Wifi, WifiOff } from 'lucide-react'

const labels = {
  live: 'Connected',
  connecting: 'Connecting',
  reconnecting: 'Reconnecting',
  offline: 'Offline',
}

export default function ConnectionBadge({ status }) {
  const connected = status === 'live'
  const Icon = connected ? Wifi : WifiOff
  return (
    <span className={`connection-badge connection-${status}`} role="status" aria-live="polite">
      <Icon size={14} aria-hidden="true" />
      {labels[status] || labels.offline}
    </span>
  )
}
