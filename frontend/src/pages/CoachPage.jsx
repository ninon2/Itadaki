import { useEffect, useRef, useState } from 'react'
import { api } from '../api/index.js'
import GoalProgress from '../components/GoalProgress.jsx'
import CoachMessage from '../components/CoachMessage.jsx'
import Spinner from '../components/Spinner.jsx'
import { todayInParis } from '../lib/dates.js'

const SUGGESTIONS = [
  "Combien de calories me reste-t-il aujourd'hui ?",
  'Fais le bilan de ma semaine.',
  'Puis-je manger une pizza ce soir ?',
  "Qu'ai-je mangé hier ?",
  'Ma répartition de macros cette semaine ?',
  'Où en suis-je de mes défis et de mon hydratation ?',
]

const HISTORY_LIMIT = 10 // le back accepte 10 messages au plus

/** Derniers echanges au format attendu par le back (les erreurs ne sont pas envoyees). */
function toHistory(messages) {
  return messages
    .filter((m) => m.role === 'user' || m.role === 'coach')
    .slice(-HISTORY_LIMIT)
    .map((m) => ({ role: m.role === 'coach' ? 'assistant' : 'user', content: m.text.slice(0, 1000) }))
}

export default function CoachPage() {
  const [data, setData] = useState({ status: 'loading' }) // { status, goal, consumed, error }
  const [goalInput, setGoalInput] = useState('')
  const [goalMessage, setGoalMessage] = useState(null)
  const [savingGoal, setSavingGoal] = useState(false)
  const [reload, setReload] = useState(0)

  const [messages, setMessages] = useState([]) // { role: 'user' | 'coach' | 'error', text }
  const [question, setQuestion] = useState('')
  const [asking, setAsking] = useState(false)
  const end = useRef(null)

  useEffect(() => {
    let cancelled = false
    const today = todayInParis()
    Promise.all([api.getGoal(), api.dailyStats(today, today)])
      .then(([goal, stats]) => {
        if (cancelled) return
        setData({ status: 'ready', goal: goal.dailyCalories, consumed: stats.at(-1)?.calories ?? 0 })
        // ne pas ecraser une valeur deja saisie pendant le chargement
        setGoalInput((typed) => (typed === '' ? (goal.dailyCalories ?? '') : typed))
      })
      .catch((error) => !cancelled && setData({ status: 'error', error }))
    return () => {
      cancelled = true
    }
  }, [reload])

  useEffect(() => {
    end.current?.scrollIntoView?.({ block: 'nearest' })
  }, [messages, asking])

  async function saveGoal(event) {
    event.preventDefault()
    setSavingGoal(true)
    setGoalMessage(null)
    try {
      const saved = await api.setGoal(Number(goalInput))
      setData((current) => ({ ...current, goal: saved.dailyCalories }))
      setGoalMessage({ ok: true, text: 'Objectif enregistré.' })
    } catch (e) {
      setGoalMessage({ ok: false, text: e.message })
    } finally {
      setSavingGoal(false)
    }
  }

  async function ask(text) {
    const clean = text.trim()
    if (clean.length < 3 || asking) return
    const history = toHistory(messages)
    setMessages((list) => [...list, { role: 'user', text: clean }])
    setQuestion('')
    setAsking(true)
    try {
      const { answer } = await api.askCoach(clean, history)
      setMessages((list) => [...list, { role: 'coach', text: answer }])
    } catch (e) {
      setMessages((list) => [...list, { role: 'error', text: e.message }])
    } finally {
      setAsking(false)
    }
  }

  return (
    <div className="coach">
      <h1>Coach nutritionnel</h1>

      <section className="card" aria-labelledby="goal-title">
        <h2 id="goal-title">Mon objectif</h2>
        {data.status === 'loading' && <p role="status" className="loading"><Spinner label="Chargement" /> Chargement…</p>}
        {data.status === 'error' && (
          <>
            <p className="error" role="alert">{data.error.message}</p>
            <button className="button secondary" onClick={() => { setData({ status: 'loading' }); setReload(reload + 1) }}>
              Réessayer
            </button>
          </>
        )}
        {data.status === 'ready' && <GoalProgress goal={data.goal} consumed={data.consumed} />}
        <form className="goal-form" onSubmit={saveGoal}>
          <label className="field">
            Objectif calorique par jour (kcal)
            <input
              type="number"
              min="800"
              max="6000"
              step="50"
              required
              value={goalInput}
              onChange={(e) => setGoalInput(e.target.value)}
            />
          </label>
          <button className="button" disabled={savingGoal}>
            {savingGoal ? 'Enregistrement…' : 'Enregistrer'}
          </button>
        </form>
        {goalMessage && (
          <p className={goalMessage.ok ? 'muted' : 'error'} role={goalMessage.ok ? 'status' : 'alert'}>{goalMessage.text}</p>
        )}
      </section>

      <section className="card" aria-labelledby="ask-title">
        <h2 id="ask-title">Poser une question</h2>
        <div className="suggestions">
          {SUGGESTIONS.map((suggestion) => (
            <button key={suggestion} type="button" className="button secondary" disabled={asking} onClick={() => ask(suggestion)}>
              {suggestion}
            </button>
          ))}
        </div>

        <div className="chat" aria-live="polite">
          {messages.length === 0 && <p className="muted">Le coach répond à partir de vos repas enregistrés et de votre objectif.</p>}
          {messages.map((message, index) => (
            message.role === 'coach'
              ? <CoachMessage key={index} text={message.text} />
              : <p key={index} className={`bubble ${message.role}`}>{message.text}</p>
          ))}
          {asking && <p className="bubble coach loading"><Spinner label="Le coach réfléchit" /> Le coach réfléchit…</p>}
          <div ref={end} />
        </div>
        {messages.length > 0 && !asking && (
          <button type="button" className="link-button" onClick={() => setMessages([])}>
            Nouvelle conversation
          </button>
        )}

        <form
          className="ask-form"
          onSubmit={(e) => {
            e.preventDefault()
            ask(question)
          }}
        >
          <input
            aria-label="Votre question"
            maxLength="500"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            placeholder="Posez votre question…"
          />
          <button className="button" disabled={asking || question.trim().length < 3}>Envoyer</button>
        </form>
      </section>
    </div>
  )
}
