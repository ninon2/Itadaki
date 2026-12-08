const parisDate = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'Europe/Paris', year: 'numeric', month: '2-digit', day: '2-digit',
})

export function todayInParis(now = new Date()) {
  return parisDate.format(now)
}

export function dateDaysAgo(date, days) {
  const [year, month, day] = date.split('-').map(Number)
  const value = new Date(Date.UTC(year, month - 1, day - days))
  return value.toISOString().slice(0, 10)
}

export function groupMealsByParisDay(meals) {
  return meals.reduce((groups, meal) => {
    const day = parisDate.format(new Date(meal.eatenAt))
    ;(groups[day] ??= []).push(meal)
    return groups
  }, {})
}

export function formatParisDay(day, options = { weekday: 'long', day: 'numeric', month: 'long' }) {
  return new Intl.DateTimeFormat('fr-FR', { ...options, timeZone: 'Europe/Paris' })
    .format(new Date(`${day}T12:00:00+02:00`))
}

export function formatParisTime(iso) {
  return new Intl.DateTimeFormat('fr-FR', {
    timeZone: 'Europe/Paris', hour: '2-digit', minute: '2-digit',
  }).format(new Date(iso))
}
