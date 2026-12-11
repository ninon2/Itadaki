import { useCallback, useEffect, useState } from 'react'
import { api } from '../api/index.js'
import { dateDaysAgo, formatParisDay, todayInParis } from '../lib/dates.js'
import { weightPoints, weightTrend } from '../lib/wellbeing.js'

const message = (err) => err?.message || 'Une erreur est survenue.'

function Hydration() {
  const [state, setState] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    api.getHydration().then(setState).catch((err) => setError(message(err)))
  }, [])

  async function change(glasses) {
    setBusy(true)
    setError(null)
    try {
      setState(await api.setHydration(glasses))
    } catch (err) {
      setError(message(err))
    } finally {
      setBusy(false)
    }
  }

  if (!state) return <section className="card"><h2>Hydratation</h2>{error ? <p className="error">{error}</p> : <p className="muted">Chargement…</p>}</section>
  const goal = state.goalGlasses
  return (
    <section className="card">
      <h2>Hydratation</h2>
      <p>
        <strong>{state.glasses}</strong> verre{state.glasses > 1 ? 's' : ''} sur {goal} aujourd’hui
      </p>
      <div className="glasses" aria-hidden="true">
        {Array.from({ length: Math.max(goal, state.glasses) }, (_, i) => (
          <span key={i} className={i < state.glasses ? 'glass full' : 'glass'}>💧</span>
        ))}
      </div>
      <div className="row-actions">
        <button type="button" className="button secondary" disabled={busy || state.glasses <= 0} onClick={() => change(state.glasses - 1)}>− 1 verre</button>
        <button type="button" className="button" disabled={busy || state.glasses >= 30} onClick={() => change(state.glasses + 1)}>+ 1 verre</button>
      </div>
      {state.glasses >= goal && <p className="success">Objectif d’hydratation atteint 🎉</p>}
      {error && <p className="error" role="alert">{error}</p>}
    </section>
  )
}

function WeightChart({ entries }) {
  const points = weightPoints(entries)
  const line = points.map((p) => `${p.x},${p.y}`).join(' ')
  return (
    <svg className="calories-chart" viewBox="0 0 720 200" role="img" aria-label="Évolution du poids">
      <title>Évolution du poids</title>
      {points.length > 1 && <polyline points={line} className="chart-line" />}
      {points.map((p) => (
        <g key={p.date}>
          <circle cx={p.x} cy={p.y} r="4" className="chart-dot" />
          <text x={p.x} y={p.y - 10} textAnchor="middle" className="chart-goal-label">{p.weightKg}</text>
        </g>
      ))}
    </svg>
  )
}

function Weight() {
  const [entries, setEntries] = useState(null)
  const [value, setValue] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  const load = useCallback(
    () =>
      api
        .listWeight({ from: dateDaysAgo(todayInParis(), 90), to: todayInParis() })
        .then(setEntries)
        .catch((err) => setError(message(err))),
    [],
  )

  useEffect(() => {
    api
      .listWeight({ from: dateDaysAgo(todayInParis(), 90), to: todayInParis() })
      .then(setEntries)
      .catch((err) => setError(message(err)))
  }, [])

  async function submit(event) {
    event.preventDefault()
    const kg = Number(value.replace(',', '.'))
    if (!Number.isFinite(kg) || kg < 20 || kg > 400) {
      setError('Saisissez un poids entre 20 et 400 kg.')
      return
    }
    setBusy(true)
    setError(null)
    try {
      await api.setWeight(kg)
      setValue('')
      await load()
    } catch (err) {
      setError(message(err))
    } finally {
      setBusy(false)
    }
  }

  async function remove(date) {
    setBusy(true)
    setError(null)
    try {
      await api.deleteWeight(date)
      await load()
    } catch (err) {
      setError(message(err))
    } finally {
      setBusy(false)
    }
  }

  const trend = entries ? weightTrend(entries) : null
  return (
    <section className="card">
      <h2>Suivi du poids</h2>
      <form className="row-actions" onSubmit={submit}>
        <label className="sr-only" htmlFor="weight-input">Poids du jour en kg</label>
        <input id="weight-input" inputMode="decimal" placeholder="Poids du jour (kg)" value={value} onChange={(e) => setValue(e.target.value)} />
        <button type="submit" className="button" disabled={busy || !value}>Enregistrer</button>
      </form>
      {error && <p className="error" role="alert">{error}</p>}
      {!entries ? (
        !error && <p className="muted">Chargement…</p>
      ) : entries.length === 0 ? (
        <p className="muted">Aucune pesée enregistrée.</p>
      ) : (
        <>
          <p>
            Dernier poids : <strong>{trend.latest} kg</strong>
            {trend.change !== null && <> · {trend.change > 0 ? '+' : ''}{trend.change} kg sur la période</>}
          </p>
          {entries.length > 1 ? (
            <div className="chart-wrap"><WeightChart entries={entries} /></div>
          ) : (
            <p className="muted">Ajoutez une deuxième pesée (un autre jour) pour voir la courbe.</p>
          )}
          <ul className="weight-list">
            {[...entries].reverse().map((entry) => (
              <li key={entry.date}>
                <span>{formatParisDay(entry.date, { day: 'numeric', month: 'short' })} : {entry.weightKg} kg</span>
                <button type="button" className="link-button" disabled={busy} onClick={() => remove(entry.date)}>Supprimer</button>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  )
}

function Challenges() {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    api.getChallenges().then(setData).catch((err) => setError(message(err)))
  }, [])

  return (
    <section className="card">
      <h2>Défis de la semaine</h2>
      {error && <p className="error" role="alert">{error}</p>}
      {!data && !error && <p className="muted">Chargement…</p>}
      {data && (
        <>
          <p className="muted">
            Du {formatParisDay(data.weekStart, { day: 'numeric', month: 'short' })} au {formatParisDay(data.weekEnd, { day: 'numeric', month: 'short' })}
          </p>
          <ul className="challenges">
            {data.challenges.map((c) => (
              <li key={c.id}>
                <div className="challenge-head">
                  <strong>{c.completed ? '✅ ' : ''}{c.title}</strong>
                  <span>{c.current}/{c.target}</span>
                </div>
                <progress max={c.target} value={c.current} aria-label={`${c.title} : ${c.current} sur ${c.target}`} />
                <p className="muted">{c.description}</p>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  )
}

export default function WellbeingPage() {
  return (
    <>
      <h1>Bien-être</h1>
      <Hydration />
      <Challenges />
      <Weight />
    </>
  )
}
