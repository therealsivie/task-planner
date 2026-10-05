import { effectScope, nextTick, ref, type EffectScope } from 'vue'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { ApiError } from '@/api/client'
import { useApiResource } from '../use-api-resource'

interface Deferred<T> {
  promise: Promise<T>
  resolve: (value: T) => void
}

function deferred<T>(): Deferred<T> {
  let resolve!: (value: T) => void
  const promise = new Promise<T>((done) => {
    resolve = done
  })
  return { promise, resolve }
}

const flushPromises = () => new Promise((done) => setTimeout(done))

let scope: EffectScope

beforeEach(() => {
  scope = effectScope()
})

afterEach(() => {
  scope.stop()
})

describe('useApiResource', () => {
  it('loads immediately', async () => {
    const resource = scope.run(() => useApiResource(() => Promise.resolve(42)))!

    expect(resource.loading.value).toBe(true)
    await flushPromises()
    expect(resource.data.value).toBe(42)
    expect(resource.loading.value).toBe(false)
  })

  it('reloads when the source changes and ignores a stale response', async () => {
    const date = ref('2026-09-28')
    const pending = new Map<string, Deferred<string>>()
    const load = () => {
      const call = deferred<string>()
      pending.set(date.value, call)
      return call.promise
    }
    const resource = scope.run(() => useApiResource(load, date))!

    date.value = '2026-09-21'
    await nextTick()
    pending.get('2026-09-21')!.resolve('settimana del 21')
    await flushPromises()
    pending.get('2026-09-28')!.resolve('settimana del 28')
    await flushPromises()

    expect(resource.data.value).toBe('settimana del 21')
    expect(resource.loading.value).toBe(false)
  })

  it('exposes the API error message', async () => {
    const resource = scope.run(() =>
      useApiResource(() => Promise.reject(new ApiError(404, 'Task 999 non trovato'))),
    )!

    await flushPromises()

    expect(resource.error.value).toBe('Task 999 non trovato')
    expect(resource.data.value).toBeNull()
  })
})
