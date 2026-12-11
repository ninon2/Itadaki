import test from 'node:test'
import assert from 'node:assert/strict'
import { mealBalance } from './balance.js'

test('un repas equilibre obtient un score eleve', () => {
  const { score, label } = mealBalance(50, 20, 30)
  assert.ok(score >= 8)
  assert.equal(label, 'Très équilibré')
})

test('un repas de lipides seuls est desequilibre', () => {
  const { score, label } = mealBalance(0, 50, 0)
  assert.ok(score <= 3)
  assert.equal(label, 'Déséquilibré')
})

test('sans energie, pas de score', () => {
  assert.deepEqual(mealBalance(0, 0, 0), { score: 0, label: 'Pas de données' })
})
