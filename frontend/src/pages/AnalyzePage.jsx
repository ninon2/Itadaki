import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api } from '../api/index.js'
import Spinner from '../components/Spinner.jsx'

const TYPES = ['image/jpeg', 'image/png', 'image/webp']
const MAX_SIZE = 10 * 1024 * 1024

// Heure locale au format attendu par <input type="datetime-local">
function nowLocal() {
  const now = new Date()
  return new Date(now - now.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}

export default function AnalyzePage() {
  const navigate = useNavigate()
  const [file, setFile] = useState(null)
  const [preview, setPreview] = useState(null)
  const [eatenAt, setEatenAt] = useState(nowLocal)
  const [hint, setHint] = useState('')
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(false)
  const [dragging, setDragging] = useState(false)

  function select(selected) {
    if (!selected || loading) return
    if (!TYPES.includes(selected.type)) return setError('Choisissez une image JPEG, PNG ou WebP.')
    if (selected.size > MAX_SIZE) return setError('La photo dépasse 10 Mo.')
    if (preview) URL.revokeObjectURL(preview)
    setError(null)
    setFile(selected)
    setPreview(URL.createObjectURL(selected))
  }

  async function submit(event) {
    event.preventDefault()
    setError(null)
    setLoading(true)
    try {
      const meal = await api.createMeal(file, {
        eatenAt: eatenAt ? new Date(eatenAt).toISOString() : undefined,
        hint: hint.trim(),
      })
      navigate(`/meals/${meal.id}`)
    } catch (e) {
      setError(e.message)
      setLoading(false)
    }
  }

  const picker = (label, props, className = '') => (
    <label className={`button secondary ${className}`}>
      {label}
      <input
        type="file"
        accept={TYPES.join(',')}
        className="visually-hidden"
        disabled={loading}
        onChange={(e) => select(e.target.files[0])}
        {...props}
      />
    </label>
  )

  return (
    <form className="card" onSubmit={submit}>
      <h1>Analyser mon assiette</h1>

      <div
        className={dragging ? 'dropzone dragging' : 'dropzone'}
        onDragOver={(e) => {
          e.preventDefault()
          setDragging(true)
        }}
        onDragLeave={(e) => !e.currentTarget.contains(e.relatedTarget) && setDragging(false)}
        onDrop={(e) => {
          e.preventDefault()
          setDragging(false)
          select(e.dataTransfer.files[0])
        }}
      >
        {preview ? (
          <div className="preview-box">
            <img src={preview} alt="Aperçu du plat" />
            {loading && (
              <div className="busy-overlay" role="status">
                <Spinner label="Analyse en cours" />
                <p>L'IA analyse votre assiette…</p>
              </div>
            )}
          </div>
        ) : (
          <p>Glissez une photo ici</p>
        )}
        <div className="row">
          {picker('Choisir une photo')}
          {picker('Prendre une photo', { capture: 'environment' }, 'touch-only')}
        </div>
      </div>

      <label className="field">
        Date et heure du repas
        <input type="datetime-local" value={eatenAt} onChange={(e) => setEatenAt(e.target.value)} />
      </label>
      <label className="field">
        Indication (facultative)
        <input value={hint} onChange={(e) => setHint(e.target.value)} placeholder="ex. plat végétarien" />
      </label>

      {error && <p className="error" role="alert">{error}</p>}

      <button className="button" disabled={!file || loading}>
        {loading ? <><Spinner label="Analyse en cours" /> Analyse en cours…</> : 'Analyser'}
      </button>
    </form>
  )
}
