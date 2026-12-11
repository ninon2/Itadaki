import test from 'node:test'
import assert from 'node:assert/strict'
import { weightPoints, weightTrend } from './wellbeing.js'

const entries = [
  { date: '2026-12-01', weightKg: 70 },
  { date: '2026-12-05', weightKg: 69 },
  { date: '2026-12-09', weightKg: 68.6 },
]

test('la tendance donne le dernier poids et la variation', () => {
  assert.deepEqual(weightTrend(entries), { latest: 68.6, change: -1.4 })
  assert.deepEqual(weightTrend([entries[0]]), { latest: 70, change: null })
  assert.deepEqual(weightTrend([]), { latest: null, change: null })
})

test('la courbe place le poids le plus haut en haut et le plus bas en bas', () => {
  const points = weightPoints(entries)
  assert.equal(points.length, 3)
  assert.ok(points[0].y < points[2].y)
  assert.equal(points[0].y, 28)
  assert.equal(points[2].y, 172)
})
