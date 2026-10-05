import { readonly, shallowRef } from 'vue'

export type NotificationKind = 'ok' | 'error'

export interface Notification {
  kind: NotificationKind
  message: string
}

const DURATION: Record<NotificationKind, number> = { ok: 4000, error: 8000 }

/** Fuori dalla funzione: una sola notifica per tutta l'app, come i vecchi flash attribute. */
const current = shallowRef<Notification | null>(null)
let timer: ReturnType<typeof setTimeout> | undefined

function dismiss(): void {
  clearTimeout(timer)
  current.value = null
}

function notify(kind: NotificationKind, message: string): void {
  clearTimeout(timer)
  current.value = { kind, message }
  timer = setTimeout(dismiss, DURATION[kind])
}

export function useNotifications() {
  return { notification: readonly(current), notify, dismiss }
}
