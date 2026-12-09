import { useState } from 'react'
import Spinner from './Spinner.jsx'

/** « L'IA s'est trompée » : l'indication part pour une nouvelle analyse (3 à 500 caractères). */
export default function FeedbackForm({ busy, onSubmit, onCancel }) {
  const [feedback, setFeedback] = useState('')
  const text = feedback.trim()

  return (
    <form
      className="panel"
      onSubmit={(e) => {
        e.preventDefault()
        onSubmit(text)
      }}
    >
      <label className="field">
        Qu'est-ce qui est faux ?
        <textarea
          autoFocus
          rows="3"
          maxLength="500"
          value={feedback}
          onChange={(e) => setFeedback(e.target.value)}
          placeholder="ex. ce n'est pas du porc mais du poulet, et il y a de la crème"
        />
      </label>
      <div className="row">
        <button className="button" disabled={busy || text.length < 3}>
          {busy ? <><Spinner label="Nouvelle analyse" /> Nouvelle analyse…</> : 'Relancer l’analyse'}
        </button>
        <button type="button" className="button secondary" disabled={busy} onClick={onCancel}>
          Annuler
        </button>
      </div>
    </form>
  )
}
