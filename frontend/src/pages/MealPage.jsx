import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { api } from '../api/index.js'
import AnalysisHistory from '../components/AnalysisHistory.jsx'
import CorrectionForm from '../components/CorrectionForm.jsx'
import FeedbackForm from '../components/FeedbackForm.jsx'
import NutritionCard from '../components/NutritionCard.jsx'
import Photo from '../components/Photo.jsx'
import Spinner from '../components/Spinner.jsx'

const date = new Intl.DateTimeFormat('fr-FR', {
  dateStyle: 'long',
  timeStyle: 'short',
  timeZone: 'Europe/Paris',
})

export default function MealPage() {
  const { id } = useParams()
  // `key` : l'etat de la page repart de zero quand on change de repas
  return <Meal key={id} id={id} />
}

function Meal({ id }) {
  const navigate = useNavigate()
  const location = useLocation()
  const returnTo = location.state?.from ?? '/'
  const returnLabel = returnTo === '/history' ? 'Retour à l’historique' : 'Retour à l’analyse'
  const [mode, setMode] = useState(null) // 'feedback' | 'correction' | 'delete'
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState(null)
  const [result, setResult] = useState({})
  const [attempt, setAttempt] = useState(0) // incremente par « Reessayer »

  useEffect(() => {
    let cancelled = false
    api
      .getMeal(id)
      .then((meal) => !cancelled && setResult({ meal }))
      .catch((error) => !cancelled && setResult({ error }))
    return () => {
      cancelled = true
    }
  }, [id, attempt])

  if (!result.meal && !result.error) return <p role="status" className="loading"><Spinner label="Chargement" /> Chargement…</p>

  if (result.error) {
    return (
      <div className="card">
        <Link className="back-link" to={returnTo}>← {returnLabel}</Link>
        <p className="error" role="alert">{result.error.message}</p>
        <button className="button" onClick={() => { setResult({}); setAttempt(attempt + 1) }}>
          Réessayer
        </button>
        <Link to="/">Analyser une autre photo</Link>
      </div>
    )
  }

  const { meal } = result
  const current = meal.current

  function open(next) {
    setActionError(null)
    setMode(next)
  }

  // En cas d'echec (422, 502…), le formulaire reste ouvert pour reessayer
  async function run(action, onSuccess) {
    setBusy(true)
    setActionError(null)
    try {
      onSuccess(await action())
      setMode(null)
    } catch (e) {
      setActionError(e.message)
    } finally {
      setBusy(false)
    }
  }
  const update = (action) => run(action, (updated) => setResult({ meal: updated }))

  return (
    <>
    <Link className="back-link meal-back-link" to={returnTo}>← {returnLabel}</Link>
    <article className="card meal">
      <div className="column">
        <Photo
          key={meal.photoUrl}
          src={meal.photoUrl}
          alt={current.dishName}
          busyLabel={busy && mode !== 'delete' ? "L'IA analyse votre assiette…" : null}
        />
        <h1>{current.dishName}</h1>
        <p className="muted">{date.format(new Date(meal.eatenAt))}</p>

        <NutritionCard values={current} />

        {current.confidence != null && (
          <p className="muted">Confiance de l'IA : {Math.round(current.confidence * 100)} %</p>
        )}
        {current.comment && <p>{current.comment}</p>}

      </div>
      <div className="column">
        {/* Pendant la correction, la liste est remplacee par le formulaire */}
        {mode !== 'correction' && (
          <section>
            <h2>Ingrédients</h2>
            {current.ingredients.length === 0 && <p className="muted">Aucun ingrédient indiqué.</p>}
            <ul className="ingredients">
              {current.ingredients.map((ingredient, index) => (
                <li key={index}>
                  <span>{ingredient.name}</span>
                  {ingredient.quantityG != null && <span>{ingredient.quantityG} g</span>}
                </li>
              ))}
            </ul>
          </section>
        )}

        {actionError && <p className="error" role="alert">{actionError}</p>}

        {mode === 'feedback' && (
          <FeedbackForm
            busy={busy}
            onCancel={() => open(null)}
            onSubmit={(feedback) => update(() => api.reanalyze(id, feedback))}
          />
        )}
        {mode === 'correction' && (
          <CorrectionForm
            analysis={current}
            busy={busy}
            onCancel={() => open(null)}
            onSubmit={(body) => update(() => api.correct(id, body))}
            onRecalculate={(request) => update(() => api.reanalyze(id, request))}
          />
        )}
        {mode === null && (
          <div className="row">
            <button className="button accent" onClick={() => open('feedback')}>
              L'IA s'est trompée
            </button>
            <button className="button secondary" onClick={() => open('correction')}>
              Corriger à la main
            </button>
          </div>
        )}

        <AnalysisHistory analyses={meal.analyses} />

        <Link className="button" to="/">Analyser une autre photo</Link>

        {mode === 'delete' ? (
          <div className="panel">
            <p>Supprimer ce repas et sa photo ? C'est définitif.</p>
            <div className="row">
              <button
                className="button accent"
                disabled={busy}
                onClick={() => run(() => api.deleteMeal(id), () => navigate('/'))}
              >
                Oui, supprimer
              </button>
              <button className="button secondary" disabled={busy} onClick={() => open(null)}>
                Annuler
              </button>
            </div>
          </div>
        ) : (
          <button className="link-button" disabled={busy} onClick={() => open('delete')}>
            Supprimer ce repas
          </button>
        )}
      </div>
    </article>
    </>
  )
}
