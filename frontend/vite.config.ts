import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import tailwindcss from '@tailwindcss/vite'

const apiProxy = {
  '/api': { target: process.env.PLANNER_API ?? 'http://127.0.0.1:8080', changeOrigin: false },
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
    tailwindcss(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    // Stesso origin della pagina: niente CORS. changeOrigin: false (la forma a stringa lo mette a
    // true) lascia a Spring Host localhost:5173, uguale all'Origin: l'OriginCheckFilter li confronta.
    proxy: apiProxy,
  },
  // vite preview serve la build di produzione: lo usano i test end-to-end, con lo stesso proxy.
  preview: {
    proxy: apiProxy,
  },
})
