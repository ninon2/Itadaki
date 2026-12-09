import { useState } from 'react'

const MACROS = [
  ['carbsG', 'Glucides (g)'],
  ['fatG', 'Lipides (g)'],
  ['proteinG', 'Protéines (g)'],
]

/** Correction manuelle. Les calories sont recalculées par le back. */
export default function CorrectionForm({ analysis, busy, onSubmit, onCancel }) {
  const [dishName, setDishName] = useState(analysis.dishName)
  const [macros, setMacros] = useState({
    carbsG: analysis.carbsG,
    fatG: analysis.fatG,
    proteinG: analysis.proteinG,
  })
  const [ingredients, setIngredients] = useState(() =>
    analysis.ingredients.map((i, key) => ({ key, name: i.name, quantityG: i.quantityG ?? '' })),
  )
  const [nextKey, setNextKey] = useState(analysis.ingredients.length)

  const change = (key, field, value) =>
    setIngredients(ingredients.map((i) => (i.key === key ? { ...i, [field]: value } : i)))

  function submit(event) {
    event.preventDefault()
    onSubmit({
      dishName: dishName.trim(),
      carbsG: Number(macros.carbsG),
      fatG: Number(macros.fatG),
      proteinG: Number(macros.proteinG),
      ingredients: ingredients
        .filter((i) => i.name.trim())
        .map((i) => ({
          name: i.name.trim(),
          quantityG: i.quantityG === '' ? null : Number(i.quantityG),
        })),
    })
  }

  return (
    <form className="panel" onSubmit={submit}>
      <label className="field">
        Nom du plat
        <input autoFocus required pattern=".*\S.*" value={dishName} onChange={(e) => setDishName(e.target.value)} />
      </label>

      <div className="macro-inputs">
        {MACROS.map(([key, label]) => (
          <label key={key} className="field">
            {label}
            <input
              type="number"
              min="0"
              step="any"
              required
              value={macros[key]}
              onChange={(e) => setMacros({ ...macros, [key]: e.target.value })}
            />
          </label>
        ))}
      </div>

      <h2>Ingrédients</h2>
      {ingredients.map((i) => (
        <div key={i.key} className="ingredient-row">
          <input aria-label="Ingrédient" value={i.name} onChange={(e) => change(i.key, 'name', e.target.value)} />
          <input
            aria-label="Quantité en grammes"
            type="number"
            min="0"
            step="any"
            placeholder="g"
            value={i.quantityG}
            onChange={(e) => change(i.key, 'quantityG', e.target.value)}
          />
          <button
            type="button"
            className="button secondary"
            aria-label={`Retirer ${i.name || 'l’ingrédient'}`}
            onClick={() => setIngredients(ingredients.filter((other) => other.key !== i.key))}
          >
            ✕
          </button>
        </div>
      ))}
      <button
        type="button"
        className="button secondary"
        onClick={() => {
          setIngredients([...ingredients, { key: nextKey, name: '', quantityG: '' }])
          setNextKey(nextKey + 1)
        }}
      >
        Ajouter un ingrédient
      </button>

      <div className="row">
        <button className="button" disabled={busy}>
          {busy ? 'Enregistrement…' : 'Enregistrer la correction'}
        </button>
        <button type="button" className="button secondary" disabled={busy} onClick={onCancel}>
          Annuler
        </button>
      </div>
    </form>
  )
}
