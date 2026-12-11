import { mealBalance } from '../lib/balance.js'

// Memes fonctions et memes formes de donnees que http.js, en memoire.
// Pour simuler une erreur : un nom de fichier contenant "413", "422" ou "502".

const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const fail = (status, detail) => {
  throw Object.assign(new Error(detail), { status })
}
const parisDay = (iso) =>
  new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Paris' }).format(new Date(iso))
const round1 = (n) => Math.round(n * 10) / 10

let nextMealId = 1
let nextAnalysisId = 1
const meals = []

function analysis(attempt, source, values, feedback = null) {
  const { carbsG, fatG, proteinG } = values
  const balance = mealBalance(carbsG, fatG, proteinG)
  return {
    id: nextAnalysisId++,
    attempt,
    source,
    feedback,
    confidence: source === 'USER' ? null : 0.78,
    comment: source === 'USER' ? null : 'Estimation simulée (mode mock).',
    createdAt: new Date().toISOString(),
    ...values,
    calories: Math.round(4 * carbsG + 4 * proteinG + 9 * fatG),
    balanceScore: balance.score,
    balanceLabel: balance.label,
  }
}

function addMeal(values, eatenAt, photoUrl, hint = null) {
  const id = nextMealId++
  const first = analysis(1, 'AI', values, hint)
  const meal = { id, photoUrl, eatenAt, createdAt: eatenAt, current: first, analyses: [first] }
  meals.push(meal)
  return meal
}

const dish = (dishName, carbsG, fatG, proteinG, ingredients) => ({
  dishName,
  carbsG,
  fatG,
  proteinG,
  ingredients: ingredients.map(([name, quantityG]) => ({ name, quantityG })),
})

const dishes = [
  dish('Poulet basquaise et riz', 58, 14.5, 41, [['poulet', 150], ['riz blanc', 180], ['poivron', 60]]),
  dish('Spaghetti bolognaise', 78, 18, 31, [['spaghetti', 220], ['bœuf haché', 100], ['tomate', 90]]),
  dish('Salade César', 18, 24, 28, [['laitue', 90], ['poulet', 110], ['parmesan', 20]]),
  dish('Porridge aux fruits', 54, 8, 12, [['flocons d’avoine', 60], ['banane', 100]]),
]

// 8 repas repartis sur les 7 derniers jours
;[0, 0, 1, 2, 3, 4, 5, 6].forEach((daysAgo, i) => {
  const date = new Date(Date.now() - daysAgo * 86_400_000 - i * 60_000)
  addMeal(dishes[i % dishes.length], date.toISOString(), '/mock/assiette.svg')
})

const find = (id) => meals.find((m) => m.id === Number(id)) ?? fail(404, `Repas ${id} introuvable`)
const copy = (value) => structuredClone(value)

function push(meal, source, values, feedback) {
  const next = analysis(meal.analyses.length + 1, source, values, feedback)
  meal.analyses.push(next)
  meal.current = next
  return copy(meal)
}

export async function createMeal(file, { eatenAt, hint } = {}) {
  await wait(2500)
  if (file.name.includes('413')) fail(413, 'La photo dépasse 10 Mo. Choisissez une image plus légère.')
  if (file.name.includes('422')) fail(422, 'La photo ne semble pas montrer de nourriture.')
  if (file.name.includes('502')) fail(502, "L'IA ne répond pas. Réessayez dans un instant.")
  const values = dishes[nextMealId % dishes.length]
  const when = eatenAt || new Date().toISOString()
  return copy(addMeal(values, when, URL.createObjectURL(file), hint || null))
}

export async function reanalyze(id, feedback) {
  await wait(2500)
  const meal = find(id)
  const { dishName, ingredients, carbsG, fatG, proteinG } = meal.current
  const values = { dishName, ingredients, carbsG, fatG: round1(fatG + 4), proteinG }
  return push(meal, 'AI_WITH_FEEDBACK', values, feedback)
}

export async function correct(id, body) {
  await wait(300)
  return push(find(id), 'USER', { ingredients: [], ...body }, null)
}

export async function listMeals({ from, to, page = 0, size = 20 } = {}) {
  await wait(300)
  const rows = meals
    .filter((m) => (!from || parisDay(m.eatenAt) >= from) && (!to || parisDay(m.eatenAt) <= to))
    .sort((a, b) => b.eatenAt.localeCompare(a.eatenAt))
  const content = rows.slice(page * size, (page + 1) * size).map((m) => {
    const { dishName, calories, carbsG, fatG, proteinG } = m.current
    const { id, photoUrl, eatenAt } = m
    return { id, photoUrl, eatenAt, dishName, calories, carbsG, fatG, proteinG, attempts: m.analyses.length }
  })
  const totalPages = Math.ceil(rows.length / size)
  return { content, page: { number: page, size, totalElements: rows.length, totalPages } }
}

export async function getMeal(id) {
  await wait(300)
  return copy(find(id))
}

export async function deleteMeal(id) {
  await wait(300)
  meals.splice(meals.indexOf(find(id)), 1)
  return null
}

export async function dailyStats(from, to) {
  await wait(300)
  const days = []
  for (let d = new Date(`${from}T12:00:00Z`); d.toISOString().slice(0, 10) <= to; d.setUTCDate(d.getUTCDate() + 1)) {
    const date = d.toISOString().slice(0, 10)
    const ofDay = meals.filter((m) => parisDay(m.eatenAt) === date).map((m) => m.current)
    const sum = (key) => round1(ofDay.reduce((total, a) => total + a[key], 0))
    days.push({ date, mealCount: ofDay.length, calories: sum('calories'), carbsG: sum('carbsG'), fatG: sum('fatG'), proteinG: sum('proteinG') })
  }
  return days
}

// --- Objectif calorique et coach (extension v1.1) ---
let dailyGoal = 2000

export async function getGoal() {
  await wait(200)
  return { dailyCalories: dailyGoal }
}

export async function setGoal(dailyCalories) {
  await wait(200)
  if (!Number.isInteger(dailyCalories) || dailyCalories < 800 || dailyCalories > 6000) {
    fail(400, 'dailyCalories : un entier entre 800 et 6000 est attendu')
  }
  dailyGoal = dailyCalories
  return { dailyCalories }
}

export async function askCoach(question, history = []) {
  void history // le mock ne tient pas compte du contexte
  await wait(1800)
  const text = question.toLowerCase()
  const today = parisDay(new Date().toISOString())
  const weekStart = parisDay(new Date(Date.now() - 6 * 86_400_000).toISOString())
  const [todayStats] = await dailyStats(today, today)
  const week = await dailyStats(weekStart, today)
  const weekTotal = week.reduce((total, day) => total + day.calories, 0)
  const prefix = '(Réponse simulée)\n'
  if (text.includes('reste')) {
    const left = dailyGoal - todayStats.calories
    return {
      answer: left >= 0
        ? `${prefix}Il te reste **${left} kcal** aujourd'hui 💪\n- Consommé : ${todayStats.calories} kcal\n- Objectif : ${dailyGoal} kcal\nConseil : garde une collation légère pour ce soir.`
        : `${prefix}Tu as dépassé ton objectif de **${-left} kcal** aujourd'hui.\n- Consommé : ${todayStats.calories} kcal\n- Objectif : ${dailyGoal} kcal\nConseil : un repas léger demain rééquilibrera la semaine.`,
    }
  }
  if (text.includes('semaine')) {
    const withMeals = week.filter((day) => day.mealCount > 0).length || 1
    return { answer: `${prefix}Cette semaine : **${weekTotal} kcal** au total 📊\n- Moyenne : ${Math.round(weekTotal / withMeals)} kcal par jour avec repas\n- Objectif : ${dailyGoal} kcal par jour\nConseil : continue d'enregistrer chaque repas.` }
  }
  return { answer: `${prefix}Aujourd'hui : **${todayStats.calories} kcal** sur ${dailyGoal}.\n- Je m'appuie sur tes repas enregistrés\nConseil : demande-moi le bilan de ta semaine !` }
}

// --- Bien-etre : hydratation, poids, defis (extension v1.2) ---
const GOAL_GLASSES = 8
const water = new Map([[parisDay(new Date().toISOString()), 3]])
const weights = new Map()
;[[0, 68.6], [3, 68.9], [7, 69.4], [12, 70.1]].forEach(([daysAgo, kg]) => {
  weights.set(parisDay(new Date(Date.now() - daysAgo * 86_400_000).toISOString()), kg)
})
const today = () => parisDay(new Date().toISOString())

export async function getHydration(date = today()) {
  await wait(150)
  return { date, glasses: water.get(date) ?? 0, goalGlasses: GOAL_GLASSES }
}

export async function setHydration(glasses, date = today()) {
  await wait(150)
  if (!Number.isInteger(glasses) || glasses < 0 || glasses > 30) fail(400, 'glasses : un entier entre 0 et 30 est attendu')
  water.set(date, glasses)
  return { date, glasses, goalGlasses: GOAL_GLASSES }
}

export async function listWeight({ from, to } = {}) {
  await wait(200)
  return [...weights.entries()]
    .filter(([date]) => (!from || date >= from) && (!to || date <= to))
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([date, weightKg]) => ({ date, weightKg }))
}

export async function setWeight(weightKg, date = today()) {
  await wait(200)
  if (typeof weightKg !== 'number' || weightKg < 20 || weightKg > 400) fail(400, 'weightKg : un poids entre 20 et 400 kg est attendu')
  const rounded = round1(weightKg)
  weights.set(date, rounded)
  return { date, weightKg: rounded }
}

export async function deleteWeight(date) {
  await wait(150)
  weights.delete(date)
}

export async function getChallenges() {
  await wait(250)
  const now = new Date()
  const weekday = (now.getUTCDay() + 6) % 7 // lundi = 0
  const weekStart = parisDay(new Date(now.getTime() - weekday * 86_400_000).toISOString())
  const weekEnd = parisDay(new Date(now.getTime() + (6 - weekday) * 86_400_000).toISOString())
  const inWeek = (date) => date >= weekStart && date <= weekEnd
  const week = meals.filter((m) => inWeek(parisDay(m.eatenAt)))
  const loggedDays = new Set(week.map((m) => parisDay(m.eatenAt))).size
  const underGoal = [...new Set(week.map((m) => parisDay(m.eatenAt)))].filter((day) =>
    week.filter((m) => parisDay(m.eatenAt) === day).reduce((sum, m) => sum + m.current.calories, 0) <= dailyGoal).length
  const hydratedDays = [...water.entries()].filter(([date, glasses]) => inWeek(date) && glasses >= GOAL_GLASSES).length
  const balanced = week.filter((m) => m.current.balanceScore >= 7).length
  const weighIns = [...weights.keys()].filter(inWeek).length
  const make = (id, title, description, current, target) => ({
    id, title, description, current: Math.min(current, target), target, completed: current >= target,
  })
  return {
    weekStart,
    weekEnd,
    challenges: [
      make('logging', 'Régularité', 'Enregistrer vos repas 5 jours cette semaine', loggedDays, 5),
      make('goal', "Sous l'objectif", `Rester sous ${dailyGoal} kcal pendant 4 jours`, underGoal, 4),
      make('water', 'Hydratation', `Boire ${GOAL_GLASSES} verres d'eau pendant 5 jours`, hydratedDays, 5),
      make('balance', 'Assiettes équilibrées', "Faire 5 repas avec un score d'équilibre d'au moins 7", balanced, 5),
      make('weight', 'Suivi du poids', 'Vous peser 2 fois cette semaine', weighIns, 2),
    ],
  }
}
