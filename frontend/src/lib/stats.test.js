import test from 'node:test'
import assert from 'node:assert/strict'
import { chartPoints, macroTotals } from './stats.js'

test('chart coordinates include each day and scale to the largest value', () => {
  const points = chartPoints([{ date: 'a', calories: 0 }, { date: 'b', calories: 100 }], 200, 100, 10)
  assert.equal(points.length, 2)
  assert.equal(points[0].x, 10)
  assert.equal(points[0].y, 90)
  assert.equal(points[1].y, 10)
})

test('macro totals add values across the selected days', () => {
  assert.deepEqual(macroTotals([
    { carbsG: 10, fatG: 2, proteinG: 4 },
    { carbsG: 5, fatG: 3, proteinG: 6 },
  ]), { carbsG: 15, fatG: 5, proteinG: 10 })
})
