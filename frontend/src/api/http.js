// Vrais appels, conformes a docs/API.md

// Messages de secours quand la reponse ne contient pas de `detail`
const FALLBACKS = {
  413: 'La photo dépasse 10 Mo. Choisissez une image plus légère.',
  422: 'La photo ne semble pas montrer de nourriture.',
  502: "L'IA ne répond pas. Réessayez dans un instant.",
}

function apiError(message, status) {
  return Object.assign(new Error(message), { status })
}

async function request(url, options) {
  let response
  try {
    response = await fetch(url, options)
  } catch {
    throw apiError('Le serveur est injoignable.', 0)
  }
  if (!response.ok) {
    // Problem Details : on affiche `detail`
    const problem = await response.json().catch(() => null)
    const message = problem?.detail ?? FALLBACKS[response.status] ?? `Erreur ${response.status} du serveur.`
    throw apiError(message, response.status)
  }
  return response.status === 204 ? null : response.json()
}

const json = (method, body) => ({
  method,
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(body),
})

function query(params) {
  const entries = Object.entries(params).filter(([, v]) => v !== undefined && v !== '')
  return new URLSearchParams(entries).toString()
}

export function createMeal(file, { eatenAt, hint } = {}) {
  const form = new FormData()
  form.append('photo', file)
  if (eatenAt) form.append('eatenAt', eatenAt)
  if (hint) form.append('hint', hint)
  return request('/api/meals', { method: 'POST', body: form })
}

export const reanalyze = (id, feedback) =>
  request(`/api/meals/${id}/reanalyze`, json('POST', { feedback }))

export const correct = (id, body) => request(`/api/meals/${id}/correction`, json('PUT', body))

export const listMeals = ({ from, to, page = 0, size = 20 } = {}) =>
  request(`/api/meals?${query({ from, to, page, size })}`)

export const getMeal = (id) => request(`/api/meals/${id}`)

export const deleteMeal = (id) => request(`/api/meals/${id}`, { method: 'DELETE' })

export const dailyStats = (from, to) => request(`/api/stats/daily?${query({ from, to })}`)

export const getGoal = () => request('/api/goal')

export const setGoal = (dailyCalories) => request('/api/goal', json('PUT', { dailyCalories }))

export const askCoach = (question, history = []) => request('/api/coach', json('POST', { question, history }))

// --- Bien-etre : hydratation, poids, defis (extension v1.2) ---
export const getHydration = (date) => request(`/api/hydration?${query({ date })}`)

export const setHydration = (glasses, date) => request('/api/hydration', json('PUT', { date, glasses }))

export const listWeight = ({ from, to } = {}) => request(`/api/weight?${query({ from, to })}`)

export const setWeight = (weightKg, date) => request('/api/weight', json('PUT', { date, weightKg }))

export const deleteWeight = (date) => request(`/api/weight/${date}`, { method: 'DELETE' })

export const getChallenges = () => request('/api/challenges')
