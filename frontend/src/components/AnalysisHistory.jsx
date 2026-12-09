const SOURCES = {
  AI: 'IA',
  AI_WITH_FEEDBACK: 'IA avec votre indication',
  USER: 'Correction manuelle',
}

const number = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 1 })

/** Toutes les tentatives, de la plus ancienne à la plus récente. */
export default function AnalysisHistory({ analyses }) {
  return (
    <section>
      <h2>Historique des analyses</h2>
      <ol className="history">
        {analyses.map((analysis, index) => (
          <li key={analysis.id}>
            <strong>
              {analysis.attempt}. {analysis.dishName} : {analysis.calories} kcal
            </strong>
            <span>
              Glucides {number.format(analysis.carbsG)} g · Lipides {number.format(analysis.fatG)} g ·
              Protéines {number.format(analysis.proteinG)} g
            </span>
            <span className="muted">
              {SOURCES[analysis.source]}
              {index === analyses.length - 1 && ' (valeurs retenues)'}
            </span>
            {analysis.feedback && <span>« {analysis.feedback} »</span>}
          </li>
        ))}
      </ol>
    </section>
  )
}
