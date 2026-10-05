/** Una data senza ora, come la manda il server: "2026-10-05". */
export type IsoDate = string

const longDate = new Intl.DateTimeFormat('it-IT', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
  year: 'numeric',
})
const weekdayDayMonth = new Intl.DateTimeFormat('it-IT', { weekday: 'long', day: 'numeric', month: 'long' })
const weekdayDay = new Intl.DateTimeFormat('it-IT', { weekday: 'long', day: 'numeric' })
const fullDate = new Intl.DateTimeFormat('it-IT', { day: 'numeric', month: 'long', year: 'numeric' })
const time = new Intl.DateTimeFormat('it-IT', { hour: '2-digit', minute: '2-digit' })

/**
 * Mezzanotte locale. new Date('2026-10-05') sarebbe mezzanotte UTC, cioè il giorno prima a ovest
 * di Greenwich: per questo la data si costruisce dai numeri.
 */
export function parseIsoDate(value: IsoDate): Date {
  return new Date(
    Number(value.slice(0, 4)),
    Number(value.slice(5, 7)) - 1,
    Number(value.slice(8, 10)),
  )
}

export function toIsoDate(value: Date): IsoDate {
  const month = String(value.getMonth() + 1).padStart(2, '0')
  const day = String(value.getDate()).padStart(2, '0')
  return `${value.getFullYear()}-${month}-${day}`
}

/** setDate sposta il giorno di calendario: a differenza di +24h non sbaglia al cambio dell'ora legale. */
export function addDays(value: IsoDate, days: number): IsoDate {
  const result = parseIsoDate(value)
  result.setDate(result.getDate() + days)
  return toIsoDate(result)
}

export function addWeeks(value: IsoDate, weeks: number): IsoDate {
  return addDays(value, weeks * 7)
}

export function formatLongDate(value: IsoDate): string {
  return longDate.format(parseIsoDate(value))
}

export function formatWeekdayDayMonth(value: IsoDate): string {
  return weekdayDayMonth.format(parseIsoDate(value))
}

export function formatWeekdayDay(value: IsoDate): string {
  return weekdayDay.format(parseIsoDate(value))
}

export function formatDate(value: IsoDate): string {
  return fullDate.format(parseIsoDate(value))
}

/** "2026-10-02T10:05:00" è già all'ora italiana: senza fuso, new Date la legge come ora locale. */
export function formatDateTime(value: string): string {
  const parsed = new Date(value)
  return `${fullDate.format(parsed)} ${time.format(parsed)}`
}
