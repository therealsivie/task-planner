import { fileURLToPath } from 'node:url'
import { mergeConfig, defineConfig, configDefaults } from 'vitest/config'
import viteConfig from './vite.config.ts'

process.env.TZ = 'Europe/Rome'

export default mergeConfig(
  viteConfig,
  defineConfig({
    test: {
      environment: 'jsdom',
      exclude: [...configDefaults.exclude, 'e2e/**', 'docs-screenshots/**'],
      root: fileURLToPath(new URL('./', import.meta.url)),
    },
  }),
)
