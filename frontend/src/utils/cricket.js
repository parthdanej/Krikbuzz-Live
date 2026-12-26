export const predictionBuckets = [
  { value: '0-5', label: '0–5 runs', hint: 'A tight over' },
  { value: '6-10', label: '6–10 runs', hint: 'A steady over' },
  { value: '11+', label: '11+ runs', hint: 'A big over' },
]

export function upsertBall(deliveries, incoming) {
  const existingIndex = deliveries.findIndex((ball) => ball.sequence === incoming.sequence)
  if (existingIndex < 0) return [...deliveries, incoming].sort((a, b) => a.sequence - b.sequence)
  return deliveries.map((ball) => ball.sequence === incoming.sequence ? { ...ball, ...incoming } : ball)
}

export function formatRunRate(value) {
  if (value === null || value === undefined || value === '') return '—'
  const runRate = Number(value)
  return Number.isFinite(runRate) ? runRate.toFixed(2) : '—'
}

export function shortDate(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return new Intl.DateTimeFormat(undefined, { day: 'numeric', month: 'short' }).format(date)
}
