const number = new Intl.NumberFormat('fr-FR')

/** Calories du jour par rapport à l'objectif. */
export default function GoalProgress({ goal, consumed }) {
  if (goal == null) {
    return <p className="muted">Aucun objectif défini : saisissez-le ci-dessous pour suivre votre journée.</p>
  }
  const left = goal - consumed
  return (
    <div className="goal-progress">
      <p>
        <strong>{number.format(consumed)}</strong> / {number.format(goal)} kcal aujourd'hui
      </p>
      <progress className={left < 0 ? 'over' : ''} value={Math.min(consumed, goal)} max={goal} aria-label="Calories du jour" />
      <p className={left < 0 ? 'error' : 'muted'}>
        {left >= 0 ? `Il vous reste ${number.format(left)} kcal.` : `Objectif dépassé de ${number.format(-left)} kcal.`}
      </p>
    </div>
  )
}
