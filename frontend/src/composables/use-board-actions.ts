import { advanceTask, createTask, errorMessage, moveOverdue, scheduleTask } from '@/api/client'
import type { IsoDate, NewTask } from '@/api/types'
import { useNotifications } from './use-notifications'

function movedMessage(count: number): string {
  if (count === 0) {
    return 'Nessun task da spostare'
  }
  return count === 1 ? '1 task spostato' : `${count} task spostati`
}

/**
 * Le azioni comuni a Settimana e Giorno: chiama l'API, notifica, poi rilegge tutto, anche dopo un
 * errore. Ordine e stato delle card li decide il server, la view non li aggiorna da sé.
 */
export function useBoardActions(...reloads: Array<() => Promise<void>>) {
  const { notify } = useNotifications()

  async function run(action: () => Promise<string | null>): Promise<boolean> {
    try {
      const message = await action()
      if (message) {
        notify('ok', message)
      }
      return true
    } catch (e) {
      notify('error', errorMessage(e))
      return false
    } finally {
      await Promise.all(reloads.map((reload) => reload()))
    }
  }

  return {
    advance: (id: number) => run(() => advanceTask(id).then(() => null)),
    schedule: (id: number, day: IsoDate | null) => run(() => scheduleTask(id, day).then(() => null)),
    create: (task: NewTask) => run(() => createTask(task).then(() => 'Task creato')),
    moveOverdue: (id: number | null) => run(() => moveOverdue(id).then(movedMessage)),
  }
}
