import { describe, expect, it } from 'vitest'
import { isWebUrl, statusLabel } from '../status'

describe('status', () => {
  it('labels every status in Italian', () => {
    expect(statusLabel('NON_SCHEDULATO')).toBe('Non schedulato')
    expect(statusLabel('DA_FARE')).toBe('Da fare')
    expect(statusLabel('IN_LAVORAZIONE')).toBe('In lavorazione')
    expect(statusLabel('FATTO')).toBe('Fatto')
  })

  it('accepts only http and https links', () => {
    expect(isWebUrl('https://gestionale.example/tasks/1')).toBe(true)
    expect(isWebUrl('http://gestionale.example')).toBe(true)
    expect(isWebUrl('javascript:alert(1)')).toBe(false)
    expect(isWebUrl('data:text/html,x')).toBe(false)
    expect(isWebUrl('non un url')).toBe(false)
    expect(isWebUrl(null)).toBe(false)
  })
})
