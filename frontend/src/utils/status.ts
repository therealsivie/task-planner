export type TaskStatus = 'NON_SCHEDULATO' | 'DA_FARE' | 'IN_LAVORAZIONE' | 'FATTO'

export const STATUS_LABELS: Record<TaskStatus, string> = {
  NON_SCHEDULATO: 'Non schedulato',
  DA_FARE: 'Da fare',
  IN_LAVORAZIONE: 'In lavorazione',
  FATTO: 'Fatto',
}

export function statusLabel(status: TaskStatus): string {
  return STATUS_LABELS[status]
}

/**
 * Il link al gestionale arriva da un import. Il backend scarta già gli schemi non web, ma in :href
 * Vue non filtra javascript:, quindi il controllo si ripete qui.
 */
export function isWebUrl(url: string | null): url is string {
  if (url === null) {
    return false
  }
  try {
    const { protocol } = new URL(url)
    return protocol === 'http:' || protocol === 'https:'
  } catch {
    return false
  }
}
