import test from 'node:test'
import assert from 'node:assert/strict'
import { dateDaysAgo, groupMealsByParisDay, todayInParis } from './dates.js'

test('uses the Paris calendar date, including its UTC offset', () => {
  assert.equal(todayInParis(new Date('2026-12-08T23:30:00Z')), '2026-12-09')
})

test('subtracts calendar days without depending on the machine timezone', () => {
  assert.equal(dateDaysAgo('2026-03-01', 1), '2026-02-28')
})

test('groups meals by their date in Paris rather than their UTC date', () => {
  const groups = groupMealsByParisDay([
    { id: 1, eatenAt: '2026-12-08T23:30:00Z' },
    { id: 2, eatenAt: '2026-12-08T12:00:00Z' },
  ])
  assert.deepEqual(Object.keys(groups), ['2026-12-09', '2026-12-08'])
  assert.equal(groups['2026-12-09'][0].id, 1)
})
