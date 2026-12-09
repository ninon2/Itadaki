import { useState } from 'react'
import Spinner from './Spinner.jsx'

/** Photo d'un repas : un spinner s'affiche tant que l'image n'est pas chargee. */
export default function Photo({ src, alt, busyLabel }) {
  const [state, setState] = useState('loading') // 'loading' | 'ready' | 'error'
  return (
    <div className="photo-box">
      {state === 'loading' && <Spinner label="Chargement de la photo" />}
      {state === 'error' && <p className="muted">Photo indisponible.</p>}
      {busyLabel && (
        <div className="busy-overlay" role="status">
          <Spinner label={busyLabel} />
          <p>{busyLabel}</p>
        </div>
      )}
      <img
        className={state === 'ready' ? 'photo' : 'photo photo-hidden'}
        src={src}
        alt={alt}
        onLoad={() => setState('ready')}
        onError={() => setState('error')}
      />
    </div>
  )
}
