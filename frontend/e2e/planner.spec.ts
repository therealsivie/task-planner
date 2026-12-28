import { expect, test, type APIRequestContext, type Locator, type Page } from '@playwright/test'

/**
 * Flussi principali nel browser, contro backend e database veri.
 * Prima di ogni test si cancellano tutti i task: così ognuno parte da una
 * board vuota e non dipende dall'ordine né da quante volte gira (--repeat-each).
 */

function uniqueTitle(prefix: string): string {
  return `${prefix} ${Date.now()}-${Math.floor(Math.random() * 1000)}`
}

/** Le sei colonne della settimana: lunedì–venerdì e, per ultima, "Non schedulati". */
function columns(page: Page): Locator {
  return page.locator('section').filter({ has: page.getByRole('heading', { level: 2 }) })
}

function unscheduledColumn(page: Page): Locator {
  return columns(page).filter({ has: page.getByRole('heading', { name: 'Non schedulati' }) })
}

function card(scope: Locator, title: string): Locator {
  return scope.locator('article').filter({ has: scope.page().getByRole('link', { name: title }) })
}

async function createUnscheduledTask(
  page: Page,
  title: string,
  project = 'Portfolio',
): Promise<void> {
  await page.getByLabel('Titolo').fill(title)
  await page.getByLabel('Progetto').fill(project)
  await page.getByRole('button', { name: 'Aggiungi' }).click()
  await expect(page.getByRole('status')).toHaveText(/Task creato/)
}

interface TaskList {
  tasks: { id: number }[]
}

/** Cancella tutti i task visibili dalla settimana corrente e dal pannello degli scaduti. */
async function deleteAllTasks(request: APIRequestContext): Promise<void> {
  const week = (await (await request.get('/api/week')).json()) as {
    days: TaskList[]
    unscheduled: { id: number }[]
  }
  const overdue = (await (await request.get('/api/overdue')).json()) as TaskList
  const ids = new Set(
    [...week.days.flatMap((day) => day.tasks), ...week.unscheduled, ...overdue.tasks].map(
      (task) => task.id,
    ),
  )
  for (const id of ids) {
    const response = await request.delete(`/api/tasks/${id}`)
    expect(response.ok(), `DELETE /api/tasks/${id}`).toBe(true)
  }
}

test.beforeEach(async ({ page, request }) => {
  await deleteAllTasks(request)
  await page.goto('/week')
  await expect(page.getByRole('heading', { level: 1, name: /Settimana del/ })).toBeVisible()
})

test('un task creato senza giorno finisce tra i non schedulati', async ({ page }) => {
  const title = uniqueTitle('Preparare la demo')
  await createUnscheduledTask(page, title)

  const created = card(unscheduledColumn(page), title)
  await expect(created).toBeVisible()
  await expect(created).toContainText('Portfolio')
  await expect(created.getByRole('button', { name: 'Stato: Non schedulato' })).toBeDisabled()
})

test('drag & drop su un giorno pianifica il task, poi lo stato avanza con un clic', async ({
  page,
}) => {
  const title = uniqueTitle('Rivedere la pull request')
  await createUnscheduledTask(page, title)

  const monday = columns(page).first()
  await page.locator('[draggable="true"]', { hasText: title }).dragTo(monday)

  const planned = card(monday, title)
  await expect(planned).toBeVisible()
  await expect(card(unscheduledColumn(page), title)).toHaveCount(0)

  await planned.getByRole('button', { name: 'Stato: Da fare' }).click()
  await expect(planned.getByRole('button', { name: 'Stato: In lavorazione' })).toBeVisible()

  // Il giorno pianificato resta dopo un ricaricamento: la modifica è sul server.
  await page.reload()
  await expect(card(columns(page).first(), title)).toBeVisible()
})

test('le note di avanzamento compaiono nel dettaglio e sulla card', async ({ page }) => {
  const title = uniqueTitle('Scrivere la documentazione')
  await createUnscheduledTask(page, title)

  await card(unscheduledColumn(page), title).getByRole('link', { name: title }).click()
  await expect(page.getByRole('heading', { level: 1, name: title })).toBeVisible()
  await expect(page.getByText('Nessuna nota')).toBeVisible()

  await page.getByLabel('Nota').fill('Struttura pronta, mancano gli esempi')
  await page.getByRole('button', { name: 'Aggiungi nota' }).click()
  await expect(page.getByRole('listitem').filter({ hasText: 'Struttura pronta' })).toBeVisible()

  await page.getByRole('link', { name: '← Settimana' }).click()
  await expect(card(unscheduledColumn(page), title)).toContainText(
    'Struttura pronta, mancano gli esempi',
  )
})

test('un task si rinomina e si elimina dal dettaglio', async ({ page }) => {
  const title = uniqueTitle('Task da rinominare')
  const renamed = `${title} (rinominato)`
  await createUnscheduledTask(page, title)

  await card(unscheduledColumn(page), title).getByRole('link', { name: title }).click()
  // Anche il form di creazione della settimana ha un campo "Titolo": prima di scrivere
  // bisogna essere sul dettaglio, altrimenti il testo può finire nel form sbagliato.
  await expect(page.getByRole('heading', { level: 1, name: title })).toBeVisible()
  await page.getByRole('textbox', { name: 'Titolo' }).fill(renamed)
  await page.getByRole('button', { name: 'Salva' }).click()
  await expect(page.getByRole('heading', { level: 1, name: renamed })).toBeVisible()

  page.once('dialog', (dialog) => void dialog.accept())
  await page.getByRole('button', { name: 'Elimina task' }).click()
  await expect(page).toHaveURL(/\/week/)
  await expect(page.getByRole('link', { name: renamed })).toHaveCount(0)
})

test('import da CSV: i task nuovi entrano, quelli già importati vengono saltati', async ({
  page,
}) => {
  const id = Date.now()
  const csv = [
    'id;title;project;status;url',
    `${id};Aggiornare la pagina dei contatti;Sito aziendale;doing;https://example.com/tasks/${id}`,
    `${id + 1};Analisi della nuova area riservata;;;`,
    `${id + 2};Task già chiuso;;done;`,
  ].join('\n')
  const file = { name: 'tasks.csv', mimeType: 'text/csv', buffer: Buffer.from(csv) }

  await page.getByRole('link', { name: 'Importa' }).click()
  await page.getByLabel('File JSON o CSV').setInputFiles(file)
  await page.getByRole('button', { name: 'Importa' }).click()
  const summary = page.locator('section', { hasText: 'Riepilogo' })
  await expect(summary.locator('dt:has-text("Importati") + dd')).toHaveText('2')
  await expect(summary.locator('dt:has-text("Esclusi") + dd')).toHaveText('1')

  await page.getByLabel('File JSON o CSV').setInputFiles(file)
  await page.getByRole('button', { name: 'Importa' }).click()
  await expect(summary.locator('dt:has-text("Importati") + dd')).toHaveText('0')
  await expect(summary.locator('dt:has-text("Saltati") + dd')).toHaveText('2')

  await page.getByRole('link', { name: 'Vai alla settimana' }).click()
  await expect(
    card(unscheduledColumn(page), 'Aggiornare la pagina dei contatti').first(),
  ).toBeVisible()
})
