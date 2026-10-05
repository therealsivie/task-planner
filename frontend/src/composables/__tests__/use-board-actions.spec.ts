import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, createTask, moveOverdue, scheduleTask } from '@/api/client'
import type { TaskDetail } from '@/api/types'
import { useBoardActions } from '../use-board-actions'
import { useNotifications } from '../use-notifications'

vi.mock('@/api/client', async (importOriginal) => {
  const actual = await importOriginal<typeof import('@/api/client')>()
  return {
    ...actual,
    advanceTask: vi.fn<typeof actual.advanceTask>(),
    createTask: vi.fn<typeof actual.createTask>(),
    moveOverdue: vi.fn<typeof actual.moveOverdue>(),
    scheduleTask: vi.fn<typeof actual.scheduleTask>(),
  }
})

const DETAIL: TaskDetail = {
  id: 1,
  title: 'Nuovo',
  project: null,
  status: 'DA_FARE',
  day: '2026-10-02',
  externalUrl: null,
  notes: [],
}

const { notification, dismiss } = useNotifications()

function reloader() {
  return vi.fn<() => Promise<void>>().mockResolvedValue(undefined)
}

afterEach(() => {
  dismiss()
  vi.clearAllMocks()
})

describe('useBoardActions', () => {
  it('notifies a created task and reloads every resource', async () => {
    vi.mocked(createTask).mockResolvedValue(DETAIL)
    const reloadWeek = reloader()
    const reloadOverdue = reloader()
    const { create } = useBoardActions(reloadWeek, reloadOverdue)

    await expect(create({ title: 'Nuovo', project: null, day: null })).resolves.toBe(true)

    expect(notification.value).toEqual({ kind: 'ok', message: 'Task creato' })
    expect(reloadWeek).toHaveBeenCalledOnce()
    expect(reloadOverdue).toHaveBeenCalledOnce()
  })

  it.each([
    [0, 'Nessun task da spostare'],
    [1, '1 task spostato'],
    [3, '3 task spostati'],
  ])('reports %i moved tasks', async (moved, message) => {
    vi.mocked(moveOverdue).mockResolvedValue(moved)

    await useBoardActions(reloader()).moveOverdue(null)

    expect(notification.value?.message).toBe(message)
  })

  it('shows the API error and still reloads', async () => {
    vi.mocked(scheduleTask).mockRejectedValue(
      new ApiError(400, 'Si pianifica solo da lunedì a venerdì'),
    )
    const reload = reloader()

    await expect(useBoardActions(reload).schedule(1, '2026-10-03')).resolves.toBe(false)

    expect(notification.value).toEqual({
      kind: 'error',
      message: 'Si pianifica solo da lunedì a venerdì',
    })
    expect(reload).toHaveBeenCalledOnce()
  })
})
