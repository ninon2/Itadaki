import { useState } from 'react'
import Spinner from './Spinner.jsx'

const signature = (list) =>
  JSON.stringify(list.map((i) => [i.name.trim(), i.quantityG === '' || i.quantityG == null ? null : Number(i.quantityG)]))

/**
 * Correction du plat : on modifie le nom et les ingredients, jamais les totaux.
 * - ingredients modifies : l'IA refait tous les calculs (route « nouvelle analyse ») ;
 * - seul le nom change : les totaux de l'analyse en cours sont conserves.
 */
export default function CorrectionForm({ analysis, busy, onSubmit, onRecalculate, onCancel }) {
  const [dishName, setDishName] = useState(analysis.dishName)
  const [ingredients, setIngredients] = useState(() =>
    analysis.ingredients.map((i, key) => ({ key, name: i.name, quantityG: i.quantityG ?? '' })),
  )
  const [nextKey, setNextKey] = useState(analysis.ingredients.length)

  const change = (key, field, value) =>
    setIngredients(ingredients.map((i) => (i.key === key ? { ...i, [field]: value } : i)))

  const cleaned = ingredients.filter((i) => i.name.trim())
  const ingredientsChanged =
    signature(ingredients) !== signature(analysis.ingredients.map((i) => ({ ...i, quantityG: i.quantityG ?? null })))
  const name = dishName.trim()

  // Demande envoyee a l'IA (route « nouvelle analyse », limitee a 500 caracteres)
  const list = cleaned
    .map((i) => (i.quantityG === '' ? i.name.trim() : `${i.name.trim()} ${Number(i.quantityG)} g`))
    .join(', ')
  const aiRequest =
    "Voici la liste d'ingrédients corrigée : " +
    list +
    '.' +
    (name !== analysis.dishName ? ` Le plat s'appelle « ${name} ».` : '') +
    ' Utilise exactement ces ingrédients et ces quantités, et recalcule les totaux.'
  const tooLong = ingredientsChanged && aiRequest.length > 500

  function submit(event) {
    event.preventDefault()
    if (ingredientsChanged) return onRecalculate(aiRequest)
    onSubmit({
      dishName: name,
      carbsG: analysis.carbsG,
      fatG: analysis.fatG,
      proteinG: analysis.proteinG,
      ingredients: cleaned.map((i) => ({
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

      {tooLong && <p className="error">Liste trop longue pour l'IA : retirez quelques ingrédients.</p>}
      {busy && ingredientsChanged && <p role="status" className="loading"><Spinner label="Recalcul en cours" /> L'IA recalcule les totaux…</p>}

      <div className="row">
        <button className="button" disabled={busy || tooLong || (ingredientsChanged && cleaned.length === 0)}>
          {busy ? <><Spinner label="Enregistrement" /> Enregistrement…</> : 'Enregistrer'}
        </button>
        <button type="button" className="button secondary" disabled={busy} onClick={onCancel}>
          Annuler
        </button>
      </div>
    </form>
  )
}
