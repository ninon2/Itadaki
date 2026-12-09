export function macroTotals(days) {
  return days.reduce((total, day) => ({
    carbsG: total.carbsG + day.carbsG,
    fatG: total.fatG + day.fatG,
    proteinG: total.proteinG + day.proteinG,
  }), { carbsG: 0, fatG: 0, proteinG: 0 })
}

export function chartPoints(days, width = 720, height = 220, padding = 28) {
  const max = Math.max(1, ...days.map((day) => day.calories))
  const step = days.length > 1 ? (width - padding * 2) / (days.length - 1) : 0
  return days.map((day, index) => ({
    ...day,
    x: padding + index * step,
    y: height - padding - (day.calories / max) * (height - padding * 2),
  }))
}
