import type {
  DayView,
  ImportResult,
  IsoDate,
  NewTask,
  OverdueView,
  TaskDetail,
  WeekView,
} from './types'

const NETWORK_ERROR = 'Il server non risponde'

/** Errore dell'API; status 0 se la richiesta non è arrivata al server. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly detail: string,
  ) {
    super(detail)
    this.name = 'ApiError'
  }
}

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.detail : 'Errore inatteso'
}

async function request<T>(url: string, init: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(url, init)
  } catch {
    throw new ApiError(0, NETWORK_ERROR)
  }
  if (!response.ok) {
    throw new ApiError(response.status, await errorDetail(response))
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

/**
 * Il detail del ProblemDetail di Spring. 502-504 li genera nginx con una pagina HTML quando il
 * backend è giù o sta ancora partendo: lì non c'è JSON da leggere.
 */
async function errorDetail(response: Response): Promise<string> {
  if ([502, 503, 504].includes(response.status)) {
    return NETWORK_ERROR
  }
  const body = (await response.json().catch(() => null)) as { detail?: unknown } | null
  return typeof body?.detail === 'string' ? body.detail : `Errore ${response.status}`
}

function json(method: string, body: unknown): RequestInit {
  return { method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }
}

function withDate(path: string, date?: IsoDate): string {
  return date ? `${path}?${new URLSearchParams({ date })}` : path
}

export function getWeek(date?: IsoDate): Promise<WeekView> {
  return request(withDate('/api/week', date), {})
}

export function getDay(date?: IsoDate): Promise<DayView> {
  return request(withDate('/api/day', date), {})
}

export function getOverdue(): Promise<OverdueView> {
  return request('/api/overdue', {})
}

export function getProjects(): Promise<string[]> {
  return request('/api/projects', {})
}

export function getTask(id: number): Promise<TaskDetail> {
  return request(`/api/tasks/${id}`, {})
}

export function createTask(task: NewTask): Promise<TaskDetail> {
  return request('/api/tasks', json('POST', task))
}

export function renameTask(id: number, title: string, project: string | null): Promise<TaskDetail> {
  return request(`/api/tasks/${id}`, json('PATCH', { title, project }))
}

export function deleteTask(id: number): Promise<void> {
  return request(`/api/tasks/${id}`, { method: 'DELETE' })
}

export function scheduleTask(id: number, day: IsoDate | null): Promise<void> {
  return request(`/api/tasks/${id}/day`, json('PUT', { day }))
}

export function advanceTask(id: number): Promise<void> {
  return request(`/api/tasks/${id}/advance`, { method: 'POST' })
}

export function addNote(id: number, text: string): Promise<TaskDetail> {
  return request(`/api/tasks/${id}/notes`, json('POST', { text }))
}

/** id null: tutti gli scaduti. Restituisce quanti task sono stati spostati. */
export async function moveOverdue(id: number | null): Promise<number> {
  const result = await request<{ moved: number }>('/api/overdue/move', json('POST', { id }))
  return result.moved
}

/** Niente Content-Type: con FormData lo imposta il browser, boundary del multipart compreso. */
export function importFile(file: File): Promise<ImportResult> {
  const body = new FormData()
  body.append('file', file)
  return request('/api/imports', { method: 'POST', body })
}
