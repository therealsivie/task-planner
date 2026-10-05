import { describe, expect, it } from 'vitest'
import {
  addDays,
  addWeeks,
  formatDate,
  formatDateTime,
  formatWeekdayDayMonth,
  formatLongDate,
  formatWeekdayDay,
  parseIsoDate,
  toIsoDate,
} from '../dates'

describe('dates', () => {
  it('parses and formats an ISO date without shifting the day', () => {
    const date = parseIsoDate('2026-10-02')

    expect(date.getFullYear()).toBe(2026)
    expect(date.getMonth()).toBe(9)
    expect(date.getDate()).toBe(2)
    expect(toIsoDate(date)).toBe('2026-10-02')
  })

  it('adds days across months and the daylight saving change', () => {
    expect(addDays('2026-09-30', 1)).toBe('2026-10-01')
    expect(addDays('2026-10-25', 1)).toBe('2026-10-26')
    expect(addDays('2026-10-05', -1)).toBe('2026-10-04')
  })

  it('adds weeks', () => {
    expect(addWeeks('2026-09-28', 1)).toBe('2026-10-05')
    expect(addWeeks('2026-09-28', -1)).toBe('2026-09-21')
  })

  it('formats dates in Italian', () => {
    expect(formatLongDate('2026-10-02')).toBe('venerdì 2 ottobre 2026')
    expect(formatWeekdayDayMonth('2026-10-02')).toBe('venerdì 2 ottobre')
    expect(formatWeekdayDay('2026-10-02')).toBe('venerdì 2')
    expect(formatDate('2026-10-02')).toBe('2 ottobre 2026')
  })

  it('formats a local date-time from the server', () => {
    expect(formatDateTime('2026-10-02T10:05:00')).toBe('2 ottobre 2026 10:05')
  })
})
