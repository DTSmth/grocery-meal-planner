import { useEffect, useRef } from 'react'
import { useAuth } from './useAuth'

/**
 * Opens an SSE connection to /api/sse and dispatches browser CustomEvents
 * for each server event. Components subscribe via window.addEventListener.
 *
 * Event names: parse.complete, parse.error, meal.added, meal.deleted,
 *              plan.updated, pantry.updated
 *
 * EventSource auto-reconnects on drop — no explicit reconnect needed.
 * If no parse.complete arrives within 30s, show a retry button (handled per-component).
 */
export function useHouseholdSSE() {
  const { token, isAuthenticated } = useAuth()
  const esRef = useRef(null)

  useEffect(() => {
    if (!isAuthenticated || !token) return

    const es = new EventSource(`/api/sse?token=${encodeURIComponent(token)}`)
    esRef.current = es

    const events = ['parse.complete', 'parse.error', 'meal.added', 'meal.deleted',
                    'plan.updated', 'pantry.updated']

    events.forEach(name => {
      es.addEventListener(name, (e) => {
        window.dispatchEvent(new CustomEvent(`sse:${name}`, {
          detail: JSON.parse(e.data),
        }))
      })
    })

    es.onerror = () => {
      // EventSource will automatically attempt reconnection
    }

    return () => {
      es.close()
      esRef.current = null
    }
  }, [token, isAuthenticated])
}
