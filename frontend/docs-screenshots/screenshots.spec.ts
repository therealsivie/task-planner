import { execFileSync } from 'node:child_process'
import { mkdirSync, readdirSync, rmSync } from 'node:fs'
import { join } from 'node:path'
import { expect, test, type APIRequestContext } from '@playwright/test'

/** Immagini del README, in docs/ alla radice del repository. */
const OUT = join(import.meta.dirname, '..', '..', 'docs')

interface WeekView {
  monday: string
  days: { date: string }[]
}

async function api<T>(
  request: APIRequestContext,
  method: string,
  url: string,
  data?: unknown,
): Promise<T> {
  const response = await request.fetch(url, { method, data })
  expect(response.ok(), `${method} ${url}`).toBe(true)
  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}

/** Una settimana di lavoro realistica: task su più progetti, stati diversi, note e uno scaduto. */
async function seed(request: APIRequestContext): Promise<string[]> {
  const week = await api<WeekView>(request, 'GET', '/api/week')
  const days = week.days.map((day) => day.date)
  const lastWeek = new Date(`${week.monday}T12:00:00Z`)
  lastWeek.setUTCDate(lastWeek.getUTCDate() - 4)

  const tasks: {
    title: string
    project: string | null
    day: string | null
    advance?: number
    notes?: string[]
  }[] = [
    {
      title: 'Aggiornare le dipendenze del backend',
      project: 'Manutenzione',
      day: lastWeek.toISOString().slice(0, 10),
    },
    {
      title: 'Revisione della pull request sul checkout',
      project: 'E-commerce',
      day: days[0]!,
      advance: 2,
    },
    {
      title: 'Stima per la nuova area riservata',
      project: 'Portale clienti',
      day: days[0]!,
      advance: 1,
      notes: ['Prima bozza pronta, manca la parte sui permessi'],
    },
    { title: 'Call di allineamento con il cliente', project: 'Portale clienti', day: days[1]! },
    { title: 'Esportazione CSV degli ordini', project: 'E-commerce', day: days[1]!, advance: 1 },
    { title: 'Test end-to-end del carrello', project: 'E-commerce', day: days[2]! },
    { title: 'Documentare le API di import', project: 'Integrazioni', day: days[3]! },
    { title: 'Rilascio in produzione', project: 'Portale clienti', day: days[4]! },
    {
      title: 'Indagare i tempi lenti della dashboard',
      project: 'Manutenzione',
      day: null,
      notes: ['La query sulle statistiche fa un full scan'],
    },
    { title: 'Bozza della newsletter tecnica', project: null, day: null },
  ]
  for (const task of tasks) {
    const created = await api<{ id: number }>(request, 'POST', '/api/tasks', {
      title: task.title,
      project: task.project,
      day: task.day,
    })
    for (let i = 0; i < (task.advance ?? 0); i++) {
      await api(request, 'POST', `/api/tasks/${created.id}/advance`)
    }
    for (const text of task.notes ?? []) {
      await api(request, 'POST', `/api/tasks/${created.id}/notes`, { text })
    }
  }
  return days
}

test('screenshot e GIF del README', async ({ page, request, browser }) => {
  test.setTimeout(120_000)
  mkdirSync(OUT, { recursive: true })
  const days = await seed(request)

  await page.setViewportSize({ width: 1440, height: 690 })
  await page.goto('/week')
  await expect(page.getByText('Stima per la nuova area riservata')).toBeVisible()
  await page.screenshot({ path: join(OUT, 'week-view.png') })

  await page.goto(`/day?date=${days[0]}`)
  await expect(page.getByText('Revisione della pull request sul checkout')).toBeVisible()
  await page.screenshot({
    path: join(OUT, 'day-view.png'),
    clip: { x: 0, y: 0, width: 1440, height: 560 },
  })

  // GIF: un task trascinato da "Non schedulati" a mercoledì, poi avanzato di stato.
  // Nella GIF conta la board: lo scaduto (già negli screenshot) passa a oggi e libera spazio.
  await api(request, 'POST', '/api/overdue/move')
  const videoDir = join(OUT, '.video')
  rmSync(videoDir, { recursive: true, force: true })
  const context = await browser.newContext({
    viewport: { width: 1280, height: 640 },
    recordVideo: { dir: videoDir, size: { width: 1280, height: 640 } },
    locale: 'it-IT',
    timezoneId: 'Europe/Rome',
  })
  const demo = await context.newPage()
  await demo.goto(test.info().project.use.baseURL + '/week')
  const title = 'Bozza della newsletter tecnica'
  await expect(demo.getByText(title)).toBeVisible()
  await demo.waitForTimeout(800)

  // Trascinamento a passi, così nel video si vede il movimento.
  const source = demo.locator('[draggable="true"]', { hasText: title })
  const target = demo
    .locator('section')
    .filter({ has: demo.getByRole('heading', { name: /^mercoled/i }) })
  await source.hover()
  await demo.mouse.down()
  const box = (await target.boundingBox())!
  await demo.mouse.move(box.x + box.width / 2, box.y + 120, { steps: 25 })
  await demo.mouse.up()
  const planned = target.locator('article', { hasText: title })
  await expect(planned).toBeVisible()
  await demo.waitForTimeout(600)
  await planned.getByRole('button', { name: /^Stato:/ }).click()
  await demo.waitForTimeout(700)
  await planned.getByRole('button', { name: /^Stato:/ }).click()
  await demo.waitForTimeout(1200)
  await context.close()

  const video = readdirSync(videoDir).find((name) => name.endsWith('.webm'))!
  const palette = join(videoDir, 'palette.png')
  const filters = 'fps=10,scale=880:-1:flags=lanczos'
  execFileSync('ffmpeg', [
    '-y',
    '-loglevel',
    'error',
    '-i',
    join(videoDir, video),
    '-vf',
    `${filters},palettegen=stats_mode=diff`,
    palette,
  ])
  execFileSync('ffmpeg', [
    '-y',
    '-loglevel',
    'error',
    '-i',
    join(videoDir, video),
    '-i',
    palette,
    '-lavfi',
    `${filters}[x];[x][1:v]paletteuse=dither=bayer:bayer_scale=5:diff_mode=rectangle`,
    join(OUT, 'drag-and-drop.gif'),
  ])
  rmSync(videoDir, { recursive: true, force: true })
})
