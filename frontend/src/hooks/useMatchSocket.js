import { useEffect, useRef, useState } from 'react'
import { buildMatchSocketUrl } from '../api/socket.js'

export default function useMatchSocket(matchId, since, enabled, onEvent) {
  const onEventRef = useRef(onEvent)
  const [connection, setConnection] = useState({ key: '', status: 'offline' })
  const connectionKey = `${matchId}:${since}`

  useEffect(() => {
    onEventRef.current = onEvent
  }, [onEvent])

  useEffect(() => {
    if (!enabled || !matchId) {
      return undefined
    }

    let disposed = false
    let socket
    let reconnectTimer
    let retryCount = 0

    const connect = () => {
      if (disposed) return

      try {
        socket = new WebSocket(buildMatchSocketUrl(matchId, since))
      } catch (error) {
        console.error('Unable to create the match WebSocket connection.', error)
        scheduleReconnect()
        return
      }

      socket.onopen = () => {
        retryCount = 0
        setConnection({ key: connectionKey, status: 'live' })
      }

      socket.onmessage = (message) => {
        try {
          onEventRef.current(JSON.parse(message.data))
        } catch (error) {
          console.error('Received an invalid match update.', error)
        }
      }

      socket.onerror = () => socket?.close()
      socket.onclose = () => {
        if (!disposed) {
          setConnection({ key: connectionKey, status: 'reconnecting' })
          scheduleReconnect()
        }
      }
    }

    const scheduleReconnect = () => {
      if (disposed) return
      const delay = Math.min(1000 * (2 ** retryCount), 16000)
      retryCount += 1
      reconnectTimer = window.setTimeout(() => {
        if (disposed) return
        setConnection({ key: connectionKey, status: 'reconnecting' })
        connect()
      }, delay)
    }

    connect()
    return () => {
      disposed = true
      window.clearTimeout(reconnectTimer)
      socket?.close(1000, 'Page closed')
    }
  }, [connectionKey, enabled, matchId, since])

  if (!enabled || !matchId) return 'offline'
  return connection.key === connectionKey ? connection.status : 'connecting'
}
