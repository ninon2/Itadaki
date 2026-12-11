// Tests de bout en bout (Selenium + Chrome) sur le front en mode simule : aucun back ni cle Groq requis.
// Lancement : npm run e2e   (Chrome doit etre installe ; Selenium Manager telecharge le pilote)
// Pour voir le navigateur pendant la demo : npm run e2e:visible (fenetre Chrome visible, pause entre les scenarios)
import { after, afterEach, before, describe, it } from 'node:test'
import assert from 'node:assert/strict'
import { spawn } from 'node:child_process'
import { mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { Builder, By, until } from 'selenium-webdriver'
import chrome from 'selenium-webdriver/chrome.js'

const PORT = 5199
const BASE = `http://127.0.0.1:${PORT}`
const TIMEOUT = 10_000
const VISIBLE = process.env.E2E_VISIBLE === '1'
const PAUSE_MS = 2000 // pause entre deux scenarios en mode visible, pour laisser le temps de voir
// PNG 1x1 valide : suffit pour le mode simule.
const PNG = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==', 'base64')

let server
let driver

const css = (selector) => driver.wait(until.elementLocated(By.css(selector)), TIMEOUT)
const xpath = (expression) => driver.wait(until.elementLocated(By.xpath(expression)), TIMEOUT)
const text = async (element) => (await element.getText()).replace(/\s+/g, ' ')
const open = (path) => driver.get(BASE + path)

before(async () => {
  server = spawn('npx', ['vite', '--port', String(PORT), '--host', '127.0.0.1', '--strictPort'], {
    env: { ...process.env, VITE_API_MOCK: 'true' },
    stdio: 'ignore',
    detached: true, // groupe de processus propre : on arrete vite et pas seulement npx
  })
  for (let i = 0; i < 60; i++) {
    try {
      if ((await fetch(BASE)).ok) break
    } catch { /* serveur pas encore pret */ }
    await new Promise((resolve) => setTimeout(resolve, 500))
  }
  const options = new chrome.Options().addArguments('--no-sandbox', '--window-size=1280,1000')
  if (!VISIBLE) options.addArguments('--headless=new')
  driver = await new Builder().forBrowser('chrome').setChromeOptions(options).build()
})

after(async () => {
  await driver?.quit()
  if (server) process.kill(-server.pid)
})

describe('Itadaki (mode simule)', () => {
  afterEach(async () => {
    if (VISIBLE) await driver.sleep(PAUSE_MS)
  })

  it('analyse une photo et affiche le resultat avec le score d\'equilibre', async () => {
    await open('/')
    const file = join(mkdtempSync(join(tmpdir(), 'itadaki-')), 'plat.png')
    writeFileSync(file, PNG)
    await driver.findElement(By.css('input[type=file]')).sendKeys(file)
    const analyze = await xpath("//button[normalize-space()='Analyser']")
    await driver.wait(until.elementIsEnabled(analyze), TIMEOUT)
    await analyze.click()
    await driver.wait(until.urlContains('/meals/'), TIMEOUT)
    const balance = await css('.balance')
    assert.match(await text(balance), /Équilibre \d+\/10/)
  })

  it('corrige un repas via la page de detail', async () => {
    await open('/history')
    await (await css('a[href^="/meals/"]')).click()
    await driver.wait(until.urlContains('/meals/'), TIMEOUT)
    await (await xpath("//button[contains(., 'Corriger')]")).click()
    assert.ok((await driver.findElements(By.css('input'))).length > 0, 'le formulaire de correction doit apparaitre')
  })

  it('affiche l\'evolution sur la page Evolution', async () => {
    await open('/dashboard')
    await css('svg.calories-chart')
    assert.match(await text(await css('main')), /Objectif/)
  })

  it('ajoute un verre d\'eau sur la page Bien-etre', async () => {
    await open('/wellbeing')
    const summary = await xpath("//section[.//h2[text()='Hydratation']]//p[strong]")
    const before = Number((await text(summary)).match(/^(\d+)/)[1])
    await (await xpath("//button[contains(., '+ 1 verre')]")).click()
    await driver.wait(async () => Number((await text(summary)).match(/^(\d+)/)[1]) === before + 1, TIMEOUT)
  })

  it('enregistre une pesee et met a jour le dernier poids', async () => {
    await open('/wellbeing')
    await (await css('#weight-input')).sendKeys('71,3')
    await (await xpath("//button[normalize-space()='Enregistrer']")).click()
    const section = await xpath("//section[.//h2[text()='Suivi du poids']]")
    await driver.wait(async () => /Dernier poids : 71.3 kg/.test(await text(section)), TIMEOUT)
  })

  it('affiche les defis de la semaine avec leur progression', async () => {
    await open('/wellbeing')
    await css('.challenges progress')
    const bars = await driver.findElements(By.css('.challenges progress'))
    assert.equal(bars.length, 5)
  })

  it('pose une question au coach et recoit une reponse', async () => {
    await open('/coach')
    await (await xpath("//button[contains(., 'bilan de ma semaine')]")).click()
    const answer = await css('.bubble.coach:not(.loading)')
    await driver.wait(async () => /Réponse simulée/.test(await text(answer)), TIMEOUT)
  })
})
