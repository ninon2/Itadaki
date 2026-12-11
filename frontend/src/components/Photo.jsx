import { useEffect, useState } from 'react'
import Spinner from './Spinner.jsx'

const SHOW_TIMER_AFTER_S = 3 // le compteur apparait apres 3 s d'attente
const SLOW_AFTER_S = 10 // au-dela, on previent l'utilisateur et on propose de reessayer

/** Ajoute un parametre pour forcer le navigateur a recharger l'image. */
function withRetry(src, attempt) {
  if (attempt === 0) return src
  return `${src}${src.includes('?') ? '&' : '?'}retry=${attempt}`
}

/**
 * Photo d'un repas : un spinner s'affiche tant que l'image n'est pas chargee.
 * Un compteur de secondes apparait si l'attente se prolonge, puis un bouton
 * « Réessayer » si elle depasse SLOW_AFTER_S.
 */
export default function Photo({ src, alt, busyLabel }) {
  const [state, setState] = useState('loading') // 'loading' | 'ready' | 'error'
  const [attempt, setAttempt] = useState(0)
  const [seconds, setSeconds] = useState(0)

  // Compteur actif seulement pendant le chargement (remis a zero par retry()).
  useEffect(() => {
    if (state !== 'loading') return undefined
    const id = setInterval(() => setSeconds((s) => s + 1), 1000)
    return () => clearInterval(id)
  }, [state, attempt])

  const retry = () => {
    setSeconds(0)
    setState('loading')
    setAttempt((n) => n + 1)
  }

  const loading = state === 'loading'
  const slow = loading && seconds >= SLOW_AFTER_S

  return (
    <div className="photo-box">
      {loading && <Spinner label="Chargement de la photo" />}
      {loading && seconds >= SHOW_TIMER_AFTER_S && (
        <div className="photo-wait" role="status">
          <p>{slow ? 'La photo met du temps à charger…' : 'Chargement de la photo…'} ({seconds} s)</p>
          {slow && (
            <button type="button" className="button secondary" onClick={retry}>
              Réessayer
            </button>
          )}
        </div>
      )}
      {state === 'error' && (
        <div className="photo-wait" role="alert">
          <p className="muted">Photo indisponible.</p>
          <button type="button" className="button secondary" onClick={retry}>
            Réessayer
          </button>
        </div>
      )}
      {busyLabel && (
        <div className="busy-overlay" role="status">
          <Spinner label={busyLabel} />
          <p>{busyLabel}</p>
        </div>
      )}
      <img
        key={attempt}
        className={state === 'ready' ? 'photo' : 'photo photo-hidden'}
        src={withRetry(src, attempt)}
        alt={alt}
        onLoad={() => setState('ready')}
        onError={() => setState('error')}
      />
    </div>
  )
}
