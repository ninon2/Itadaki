// Meme formule que le back (MealBalance.java) : sert au mode simule.
// Plages de reference, en % des calories : glucides 40-60, lipides 20-35, proteines 15-35.
const outside = (value, min, max) => (value < min ? min - value : value > max ? value - max : 0)

export function balanceLabel(score) {
  if (score >= 8) return 'Très équilibré'
  if (score >= 6) return 'Plutôt équilibré'
  if (score >= 4) return 'À rééquilibrer'
  return 'Déséquilibré'
}

export function mealBalance(carbsG, fatG, proteinG) {
  const energy = 4 * carbsG + 9 * fatG + 4 * proteinG
  if (energy <= 0) return { score: 0, label: 'Pas de données' }
  const distance =
    outside((100 * 4 * carbsG) / energy, 40, 60) +
    outside((100 * 9 * fatG) / energy, 20, 35) +
    outside((100 * 4 * proteinG) / energy, 15, 35)
  const score = Math.max(0, Math.round(10 - 0.25 * distance))
  return { score, label: balanceLabel(score) }
}
