const MACROS = [
  ['carbsG', 'Glucides', 'carbs'],
  ['fatG', 'Lipides', 'fat'],
  ['proteinG', 'Protéines', 'protein'],
]

const number = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 1 })

/** Calories et macros. `values` : une Analysis ou un MealSummary. */
export default function NutritionCard({ values }) {
  return (
    <div>
      <p className="calories">
        {number.format(values.calories)} <small>kcal</small>
      </p>
      <dl className="macros">
        {MACROS.map(([key, label, className]) => (
          <div key={key} className={`macro ${className}`}>
            <dt>{label}</dt>
            <dd>{number.format(values[key])} g</dd>
          </div>
        ))}
      </dl>
      {values.balanceScore != null && (
        <p className={`balance ${values.balanceScore >= 8 ? 'good' : values.balanceScore >= 6 ? 'ok' : 'low'}`}>
          Équilibre <strong>{values.balanceScore}/10</strong> · {values.balanceLabel}
        </p>
      )}
    </div>
  )
}
