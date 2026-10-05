import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useNotifications } from '../use-notifications'

const { notification, notify, dismiss } = useNotifications()

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  dismiss()
  vi.useRealTimers()
})

describe('useNotifications', () => {
  it('hides a confirmation after 4 seconds', () => {
    notify('ok', 'Task creato')

    vi.advanceTimersByTime(3999)
    expect(notification.value).toEqual({ kind: 'ok', message: 'Task creato' })
    vi.advanceTimersByTime(1)
    expect(notification.value).toBeNull()
  })

  it('keeps errors on screen for 8 seconds', () => {
    notify('error', 'Il server non risponde')

    vi.advanceTimersByTime(7999)
    expect(notification.value?.message).toBe('Il server non risponde')
    vi.advanceTimersByTime(1)
    expect(notification.value).toBeNull()
  })

  it('replaces the current notification and restarts the timer', () => {
    notify('error', 'Primo')
    vi.advanceTimersByTime(7000)
    notify('ok', 'Secondo')

    vi.advanceTimersByTime(3999)
    expect(notification.value?.message).toBe('Secondo')
    vi.advanceTimersByTime(1)
    expect(notification.value).toBeNull()
  })
})
