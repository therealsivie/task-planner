import { defineConfig } from '@playwright/test'
import base from './playwright.config'

/**
 * Screenshot e GIF del README (docs/): `pnpm docs:screenshots`.
 * Stessi server dei test end-to-end, con un database nuovo riempito di dati dimostrativi.
 */
export default defineConfig({
  ...base,
  testDir: './docs-screenshots',
  retries: 0,
  reporter: 'list',
})
