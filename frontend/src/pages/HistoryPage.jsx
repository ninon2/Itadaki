import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api/index.js'
import { dateDaysAgo, formatParisDay, formatParisTime, groupMealsByParisDay, todayInParis } from '../lib/dates.js'

const PAGE_SIZE = 5
const kcal = new Intl.NumberFormat('fr-FR')

export default function HistoryPage() {
  const today = todayInParis()
  const [from, setFrom] = useState(() => dateDaysAgo(today, 30))
  const [to, setTo] = useState(today)
  const [page, setPage] = useState(0)
  const [result, setResult] = useState(null)
  const [totals, setTotals] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    Promise.all([
      api.listMeals({ from, to, page, size: PAGE_SIZE }),
      api.dailyStats(from, to),
    ]).then(([meals, stats]) => {
      if (!active) return
      setResult(meals)
      setTotals(stats)
    }).catch((e) => {
      if (active) setError(e.message || 'Impossible de charger l’historique.')
    }).finally(() => active && setLoading(false))
    return () => { active = false }
  }, [from, to, page, retry])

  function updateRange(setter, value) {
    setLoading(true)
    setError('')
    setter(value)
    setPage(0)
  }

  function changePage(nextPage) {
    setLoading(true)
    setError('')
    setPage(nextPage)
  }

  function retryLoad() {
    setLoading(true)
    setError('')
    setRetry((value) => value + 1)
  }

  const grouped = groupMealsByParisDay(result?.content ?? [])
  const dailyCalories = new Map(totals.map((day) => [day.date, day.calories]))
  const totalPages = result?.page.totalPages ?? 0

  return (
    <section className="consultation-page">
      <div className="page-heading">
        <div><p className="eyebrow">Vos repas, jour après jour</p><h1>Historique</h1></div>
        <Link className="button" to="/">+ Analyser un repas</Link>
      </div>

      <div className="card filters">
        <label className="field">Du <input type="date" value={from} max={to} onChange={(e) => e.target.value && updateRange(setFrom, e.target.value)} /></label>
        <label className="field">Au <input type="date" value={to} min={from} max={today} onChange={(e) => e.target.value && updateRange(setTo, e.target.value)} /></label>
      </div>

      {error && <div className="card empty-state"><p className="error" role="alert">{error}</p><button className="button secondary" onClick={retryLoad}>Réessayer</button></div>}
      {loading && <p className="loading-state" role="status">Chargement de vos repas…</p>}
      {!loading && !error && result?.content.length === 0 && (
        <div className="card empty-state"><span className="empty-icon" aria-hidden="true">◌</span><h2>Aucun repas sur cette période</h2><p className="muted">Essayez d’élargir les dates ou analysez votre prochain repas.</p><Link className="button" to="/">Analyser une assiette</Link></div>
      )}

      {!loading && !error && Object.entries(grouped).map(([day, meals]) => (
        <section className="day-group" key={day} aria-label={formatParisDay(day)}>
          <div className="day-heading"><h2>{formatParisDay(day)}</h2><span>{kcal.format(dailyCalories.get(day) ?? 0)} kcal ce jour</span></div>
          <div className="meal-list">
            {meals.map((meal) => (
              <Link className="meal-row" to={`/meals/${meal.id}`} state={{ from: '/history' }} key={meal.id}>
                <img src={meal.photoUrl} alt="" />
                <span className="meal-row-name"><strong>{meal.dishName}</strong><small>{formatParisTime(meal.eatenAt)}</small></span>
                <strong className="meal-row-kcal">{kcal.format(meal.calories)} <small>kcal</small></strong>
                <span className="row-arrow" aria-hidden="true">›</span>
              </Link>
            ))}
          </div>
        </section>
      ))}

      {!loading && totalPages > 1 && <nav className="pagination" aria-label="Pages de l’historique">
        <button className="button secondary" disabled={page === 0} onClick={() => changePage(page - 1)}>← Précédent</button>
        <span>Page {page + 1} sur {totalPages}</span>
        <button className="button secondary" disabled={page + 1 >= totalPages} onClick={() => changePage(page + 1)}>Suivant →</button>
      </nav>}
    </section>
  )
}
