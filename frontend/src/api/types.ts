import type { IsoDate } from '@/utils/dates'
import type { TaskStatus } from '@/utils/status'

export type { IsoDate, TaskStatus }

export interface TaskCard {
  id: number
  title: string
  project: string | null
  status: TaskStatus
  day: IsoDate | null
  latestNote: string | null
  externalUrl: string | null
  overdue: boolean
}

export interface DayColumn {
  date: IsoDate
  today: boolean
  tasks: TaskCard[]
}

export interface StatusGroup {
  status: TaskStatus
  tasks: TaskCard[]
}

export interface WeekView {
  monday: IsoDate
  today: IsoDate
  days: DayColumn[]
  unscheduled: TaskCard[]
}

export interface DayView {
  date: IsoDate
  today: IsoDate
  /** Il giorno precompilato nel form: lunedì se date cade nel weekend. */
  createDay: IsoDate
  groups: StatusGroup[]
}

export interface OverdueView {
  today: IsoDate
  /** Dove "Sposta" mette i task: oggi, o lunedì nel weekend. */
  target: IsoDate
  tasks: TaskCard[]
}

export interface NoteView {
  text: string
  /** Ora locale italiana senza fuso: "2026-10-02T10:05:00". */
  createdAt: string
}

export interface TaskDetail {
  id: number
  title: string
  project: string | null
  status: TaskStatus
  day: IsoDate | null
  externalUrl: string | null
  notes: NoteView[]
}

export interface ImportResult {
  imported: number
  skipped: number
  excluded: number
  errors: string[]
}

export interface NewTask {
  title: string
  project: string | null
  day: IsoDate | null
}
