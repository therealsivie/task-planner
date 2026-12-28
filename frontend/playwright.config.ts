import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { defineConfig, devices } from '@playwright/test'

/**
 * Test end-to-end: avviano il backend vero, con un database SQLite temporaneo, e la build di
 * produzione del frontend servita da `vite preview`, che inoltra /api al backend.
 * Porte diverse da quelle di tutti i giorni (8080, 5173), così i test non toccano un planner avviato.
 *
 * Il backend va compilato prima: `cd backend && ./mvnw package -DskipTests`.
 */
const BACKEND_PORT = 18080
const FRONTEND_PORT = 4173
const database = join(mkdtempSync(join(tmpdir(), 'task-planner-e2e-')), 'planner.db')

export default defineConfig({
  testDir: './e2e',
  fullyParallel: false,
  // Un solo worker: tutti i test condividono lo stesso backend e lo stesso database.
  workers: 1,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: `http://localhost:${FRONTEND_PORT}`,
    trace: 'retain-on-failure',
    locale: 'it-IT',
    timezoneId: 'Europe/Rome',
  },
  projects: [
    {
      name: 'chromium',
      use: {
        ...devices['Desktop Chrome'],
        viewport: { width: 1440, height: 900 },
        // LANG: i campi data del browser in formato italiano, come l'interfaccia.
        launchOptions: {
          env: { ...process.env, LANG: 'it_IT.UTF-8', LANGUAGE: 'it' },
          ...(process.env.CHROMIUM_PATH ? { executablePath: process.env.CHROMIUM_PATH } : {}),
        },
      },
    },
  ],
  webServer: [
    {
      command: `java -jar ../backend/target/task-planner.jar --server.port=${BACKEND_PORT} --planner.db-path=${database}`,
      url: `http://127.0.0.1:${BACKEND_PORT}/api/projects`,
      timeout: 120_000,
      reuseExistingServer: false,
      env: { TZ: 'Europe/Rome' },
    },
    {
      command: `pnpm build-only && pnpm preview --port ${FRONTEND_PORT} --strictPort`,
      url: `http://localhost:${FRONTEND_PORT}`,
      timeout: 120_000,
      reuseExistingServer: false,
      env: { PLANNER_API: `http://127.0.0.1:${BACKEND_PORT}` },
    },
  ],
})
