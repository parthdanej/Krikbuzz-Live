import { useCallback, useEffect, useState } from 'react'
import { getErrorMessage } from '../api/client.js'
import { matchApi } from '../api/services.js'
import useMatchSocket from './useMatchSocket.js'
import { upsertBall } from '../utils/cricket.js'

export default function useLiveMatch(matchId) {
  const [match, setMatch] = useState(null)
  const [deliveries, setDeliveries] = useState([])
  const [aiSequences, setAiSequences] = useState(() => new Set())
  const [initialSequence, setInitialSequence] = useState(null)
  const [loadState, setLoadState] = useState({ matchId: null, loading: true, error: '' })
  const [scoreError, setScoreError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([matchApi.list(), matchApi.balls(matchId, 0)])
      .then(([matches, balls]) => {
        const found = matches.find((item) => item.id === matchId)
        if (!found) throw new Error('This match could not be found.')
        if (active) {
          setMatch(found)
          setDeliveries(balls)
          setInitialSequence(found.lastSequence)
          setAiSequences(new Set())
          setLoadState({ matchId, loading: false, error: '' })
        }
      })
      .catch((loadError) => {
        if (active) {
          setLoadState({
            matchId,
            loading: false,
            error: getErrorMessage(loadError, 'Unable to load this match.'),
          })
        }
      })
    return () => { active = false }
  }, [matchId])

  const refreshScore = useCallback(async () => {
    try {
      const matches = await matchApi.list()
      const found = matches.find((item) => item.id === matchId)
      if (found) setMatch(found)
    } catch (refreshError) {
      setScoreError(getErrorMessage(refreshError, 'Unable to refresh the score.'))
    }
  }, [matchId])

  const onEvent = useCallback((event) => {
    if (event.type === 'ball' && event.ball) {
      setDeliveries((current) => upsertBall(current, event.ball))
      refreshScore()
    }
    if (event.type === 'commentary' && typeof event.commentary === 'string') {
      setDeliveries((current) => current.map((ball) =>
        ball.sequence === event.seq ? { ...ball, commentary: event.commentary } : ball))
      setAiSequences((current) => new Set(current).add(event.seq))
    }
  }, [refreshScore])

  const connection = useMatchSocket(matchId, initialSequence ?? 0, initialSequence !== null, onEvent)

  const currentLoadState = loadState.matchId === matchId
    ? loadState
    : { loading: true, error: '' }
  return {
    match,
    deliveries,
    aiSequences,
    connection,
    loading: currentLoadState.loading,
    error: currentLoadState.error,
    scoreError,
  }
}
