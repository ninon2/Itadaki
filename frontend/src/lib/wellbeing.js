/** Dernier poids et variation depuis la premiere pesee de la liste (ordonnee par date). */
export function weightTrend(entries) {
  if (entries.length === 0) return { latest: null, change: null }
  const latest = entries[entries.length - 1].weightKg
  const change = entries.length > 1 ? Math.round((latest - entries[0].weightKg) * 10) / 10 : null
  return { latest, change }
}

/** Points d'une courbe de poids : x regulier, y mis a l'echelle entre le min et le max (marge incluse). */
export function weightPoints(entries, width = 720, height = 200, padding = 28) {
  if (entries.length === 0) return []
  const values = entries.map((e) => e.weightKg)
  const min = Math.min(...values)
  const max = Math.max(...values)
  const span = max - min || 1
  const step = entries.length > 1 ? (width - padding * 2) / (entries.length - 1) : 0
  return entries.map((entry, index) => ({
    ...entry,
    x: entries.length > 1 ? padding + index * step : width / 2,
    y: height - padding - ((entry.weightKg - min) / span) * (height - padding * 2),
  }))
}
