import { describe, expect, it } from 'vitest'
import { formatRunRate, predictionBuckets, upsertBall } from './cricket.js'

describe('cricket display and update helpers', () => {
  it('uses the exact supported runs buckets accepted by the API', () => {
    expect(predictionBuckets.map((bucket) => bucket.value)).toEqual(['0-5', '6-10', '11+'])
  })

  it('updates duplicate delivery events without duplicating the ball', () => {
    const first = { sequence: 2, commentary: 'Original' }
    const next = upsertBall([{ sequence: 1 }, first], { sequence: 2, commentary: 'AI update' })

    expect(next).toHaveLength(2)
    expect(next[1].commentary).toBe('AI update')
  })

  it('formats available run rates and avoids presenting missing values as scores', () => {
    expect(formatRunRate(7.5)).toBe('7.50')
    expect(formatRunRate(null)).toBe('—')
    expect(formatRunRate('unknown')).toBe('—')
  })
})
