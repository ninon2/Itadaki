import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api/index.js'
import { dateDaysAgo, formatParisDay, todayInParis } from '../lib/dates.js'
import { chartPoints, goalLineY, macroTotals } from '../lib/stats.js'

const kcal = new Intl.NumberFormat('fr-FR')
const macros = [
  { key: 'carbsG', label: 'Glucides', color: 'var(--carbs)' },
  { key: 'fatG', label: 'Lipides', color: 'var(--fat)' },
  { key: 'proteinG', label: 'Protéines', color: 'var(--protein)' },
]

function CaloriesChart({ days, goal }) {
  const points = chartPoints(days, 720, 220, 28, goal || 0)
  const goalY = goal ? goalLineY(days, goal) : null
  const line = points.map((point) => `${point.x},${point.y}`).join(' ')
  return (
    <div className="chart-wrap">
      <svg className="calories-chart" viewBox="0 0 720 220" role="img" aria-labelledby="chart-title chart-desc">
        <title id="chart-title">Calories consommées par jour</title>
        <desc id="chart-desc">{days.map((day) => `${formatParisDay(day.date, { day: 'numeric', month: 'short' })} : ${day.calories} kcal`).join(' ; ')}</desc>
        {[0, 1, 2, 3].map((lineIndex) => {
          const y = 28 + lineIndex * (164 / 3)
          return <line key={lineIndex} x1="28" x2="692" y1={y} y2={y} className="chart-grid" />
        })}
        {goalY !== null && (
          <g>
            <line x1="28" x2="692" y1={goalY} y2={goalY} className="chart-goal" />
            <text x="692" y={goalY - 6} textAnchor="end" className="chart-goal-label">{`Objectif ${kcal.format(goal)} kcal`}</text>
          </g>
        )}
        {points.length > 1 && <polyline points={line} className="chart-line" />}
        {points.map((point) => <g key={point.date}><circle cx={point.x} cy={point.y} r="5" className="chart-dot"><title>{`${formatParisDay(point.date)} : ${point.calories} kcal`}</title></circle></g>)}
      </svg>
      <div className="chart-labels" aria-hidden="true">
        {days.filter((_, index) => index === 0 || index === days.length - 1 || index % (days.length > 10 ? 5 : 2) === 0).map((day) => <span key={day.date}>{formatParisDay(day.date, { day: 'numeric', month: 'short' })}</span>)}
      </div>
    </div>
  )
}

export default function DashboardPage() {
  const [period, setPeriod] = useState(7)
  const [days, setDays] = useState([])
  const [goal, setGoal] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [retry, setRetry] = useState(0)
  const today = todayInParis()
  const from = dateDaysAgo(today, period - 1)

  useEffect(() => {
    let active = true
    api.dailyStats(from, today).then((stats) => {
      if (active) setDays(stats)
    }).catch((e) => {
      if (active) setError(e.message || 'Impossible de charger les statistiques.')
    }).finally(() => active && setLoading(false))
    return () => { active = false }
  }, [from, today, retry])

  // L'objectif est facultatif : s'il ne charge pas, le graphique s'affiche sans ligne d'objectif.
  useEffect(() => {
    let active = true
    api.getGoal().then((value) => { if (active) setGoal(value.dailyCalories) }).catch(() => {})
    return () => { active = false }
  }, [])

  const totals = useMemo(() => macroTotals(days), [days])
  const macroSum = totals.carbsG + totals.fatG + totals.proteinG
  const average = days.length ? Math.round(days.reduce((sum, day) => sum + day.calories, 0) / days.length) : 0
  const hasMeals = days.some((day) => day.mealCount > 0)

  function changePeriod(value) {
    setLoading(true)
    setError('')
    setPeriod(value)
  }

  function retryLoad() {
    setLoading(true)
    setError('')
    setRetry((value) => value + 1)
  }

  return (
    <section className="consultation-page dashboard-page">
      <div className="page-heading">
        <div><p className="eyebrow">Un aperçu de vos habitudes</p><h1>Évolution</h1></div>
        <Link className="button secondary" to="/history">← Historique</Link>
      </div>

      <div className="period-switch" role="group" aria-label="Période affichée">
        {[7, 30].map((value) => <button key={value} className={period === value ? 'period-button active' : 'period-button'} aria-pressed={period === value} onClick={() => changePeriod(value)}>{value} jours</button>)}
      </div>

      {error && <div className="card empty-state"><p className="error" role="alert">{error}</p><button className="button secondary" onClick={retryLoad}>Réessayer</button></div>}
      {loading && <p className="loading-state" role="status">Chargement de votre évolution…</p>}
      {!loading && !error && !hasMeals && <div className="card empty-state"><span className="empty-icon" aria-hidden="true">⌁</span><h2>Votre évolution apparaîtra ici</h2><p className="muted">Ajoutez quelques repas pour suivre vos apports au fil des jours.</p><Link className="button" to="/">Analyser un repas</Link></div>}

      {!loading && !error && hasMeals && <>
        <div className="stat-highlight card"><span className="stat-icon" aria-hidden="true">↗</span><div><p className="muted">Moyenne quotidienne</p><p className="average-value">{kcal.format(average)} <small>kcal / jour</small></p></div><span className="period-note">sur {period} jours</span></div>

        <section className="card data-card"><div className="section-title"><div><p className="eyebrow">Énergie</p><h2>Calories par jour</h2></div><span className="chart-unit">kcal</span></div><CaloriesChart days={days} goal={goal} /></section>

        <section className="card data-card"><div className="section-title"><div><p className="eyebrow">Sur la période</p><h2>Répartition des macros</h2></div></div>
          <div className="macro-stack" role="img" aria-label={macros.map((macro) => `${macro.label} ${Math.round(macroSum ? totals[macro.key] / macroSum * 100 : 0)} %`).join(', ')}>
            {macros.map((macro) => <span key={macro.key} style={{ width: `${macroSum ? totals[macro.key] / macroSum * 100 : 0}%`, background: macro.color }} />)}
          </div>
          <div className="macro-legend">{macros.map((macro) => <div className="macro-legend-item" key={macro.key}><span className="legend-dot" style={{ background: macro.color }} /><span>{macro.label}<small>{kcal.format(Math.round(totals[macro.key]))} g</small></span><strong>{Math.round(macroSum ? totals[macro.key] / macroSum * 100 : 0)}%</strong></div>)}</div>
        </section>
      </>}
    </section>
  )
}
