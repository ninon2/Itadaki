export function macroTotals(days) {
  return days.reduce((total, day) => ({
    carbsG: total.carbsG + day.carbsG,
    fatG: total.fatG + day.fatG,
    proteinG: total.proteinG + day.proteinG,
  }), { carbsG: 0, fatG: 0, proteinG: 0 })
}

/** Valeur maximale de l'axe : inclut l'objectif pour que sa ligne reste dans le graphique. */
function chartMax(days, goal = 0) {
  return Math.max(1, goal || 0, ...days.map((day) => day.calories))
}

/** Position verticale de la ligne d'objectif, avec la meme echelle que les points. */
export function goalLineY(days, goal, height = 220, padding = 28) {
  return height - padding - (goal / chartMax(days, goal)) * (height - padding * 2)
}

export function chartPoints(days, width = 720, height = 220, padding = 28, goal = 0) {
  const max = chartMax(days, goal)
  const step = days.length > 1 ? (width - padding * 2) / (days.length - 1) : 0
  return days.map((day, index) => ({
    ...day,
    x: padding + index * step,
    y: height - padding - (day.calories / max) * (height - padding * 2),
  }))
}
