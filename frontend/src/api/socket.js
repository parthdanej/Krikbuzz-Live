export function buildMatchSocketUrl(matchId, since = 0) {
  const configuredUrl = import.meta.env.VITE_WS_URL?.trim()
  const apiUrl = import.meta.env.VITE_API_URL?.trim()
  const base = configuredUrl || apiUrl || window.location.origin
  const url = new URL(base, window.location.origin)

  if (url.protocol === 'http:') url.protocol = 'ws:'
  if (url.protocol === 'https:') url.protocol = 'wss:'
  if (url.protocol !== 'ws:' && url.protocol !== 'wss:') {
    throw new Error('VITE_WS_URL must use ws:// or wss://.')
  }

  url.pathname = '/ws'
  url.search = new URLSearchParams({
    matchId: String(matchId),
    since: String(since),
  }).toString()
  return url.toString()
}
