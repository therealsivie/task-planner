import { shallowRef, watch, type WatchSource } from 'vue'
import { errorMessage } from '@/api/client'

/**
 * Dati letti dall'API, con stato di caricamento ed errore. Con `source` (per esempio la data in
 * query) rilegge a ogni cambio: Vue riusa la stessa view passando da /week?date=A a ?date=B.
 * Solo l'ultima chiamata può scrivere: una risposta vecchia arrivata tardi viene scartata.
 */
export function useApiResource<T>(load: () => Promise<T>, source?: WatchSource) {
  const data = shallowRef<T | null>(null)
  const loading = shallowRef(false)
  const error = shallowRef<string | null>(null)
  let latest = 0

  async function reload(): Promise<void> {
    const call = ++latest
    loading.value = true
    try {
      const result = await load()
      if (call === latest) {
        data.value = result
        error.value = null
      }
    } catch (e) {
      if (call === latest) {
        error.value = errorMessage(e)
      }
    } finally {
      if (call === latest) {
        loading.value = false
      }
    }
  }

  if (source) {
    watch(source, () => reload(), { immediate: true })
  } else {
    void reload()
  }

  return { data, loading, error, reload }
}
