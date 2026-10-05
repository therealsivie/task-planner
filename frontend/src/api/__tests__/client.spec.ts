import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, createTask, errorMessage, getWeek, moveOverdue, scheduleTask } from '../client'

function respond(status: number, body: string, contentType = 'application/json') {
  const fetchMock = vi.fn<typeof fetch>().mockResolvedValue(
    new Response(status === 204 ? null : body, { status, headers: { 'Content-Type': contentType } }),
  )
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

async function failure(promise: Promise<unknown>): Promise<ApiError> {
  const error = await promise.catch((e: unknown) => e)
  expect(error).toBeInstanceOf(ApiError)
  return error as ApiError
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('client', () => {
  it('reads JSON and passes the date as a query parameter', async () => {
    const fetchMock = respond(200, '{"monday":"2026-09-28"}')

    const week = await getWeek('2026-09-30')

    expect(week.monday).toBe('2026-09-28')
    expect(fetchMock).toHaveBeenCalledWith('/api/week?date=2026-09-30', expect.anything())
  })

  it('sends JSON bodies', async () => {
    const fetchMock = respond(201, '{"id":1}')

    await createTask({ title: 'Nuovo', project: null, day: '2026-09-30' })

    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(url).toBe('/api/tasks')
    expect(init.method).toBe('POST')
    expect(new Headers(init.headers).get('Content-Type')).toBe('application/json')
    expect(JSON.parse(init.body as string)).toEqual({
      title: 'Nuovo',
      project: null,
      day: '2026-09-30',
    })
  })

  it('resolves 204 responses without parsing a body', async () => {
    respond(204, '')

    await expect(scheduleTask(1, null)).resolves.toBeUndefined()
  })

  it('returns how many overdue tasks were moved', async () => {
    respond(200, '{"moved":3}')

    await expect(moveOverdue(null)).resolves.toBe(3)
  })

  it('uses the problem detail as the error message', async () => {
    respond(400, '{"status":400,"detail":"Il titolo è obbligatorio"}', 'application/problem+json')

    const error = await failure(createTask({ title: '', project: null, day: null }))

    expect(error.status).toBe(400)
    expect(error.detail).toBe('Il titolo è obbligatorio')
    expect(errorMessage(error)).toBe('Il titolo è obbligatorio')
  })

  it('reports a gateway error with an HTML body as an unreachable server', async () => {
    respond(502, '<html><body>Bad Gateway</body></html>', 'text/html')

    const error = await failure(getWeek())

    expect(error.status).toBe(502)
    expect(error.detail).toBe('Il server non risponde')
  })

  it('reports a network failure as an unreachable server', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    const error = await failure(getWeek())

    expect(error.status).toBe(0)
    expect(error.detail).toBe('Il server non risponde')
  })

  it('falls back to the status code when there is no detail', async () => {
    respond(500, 'boom', 'text/plain')

    expect((await failure(getWeek())).detail).toBe('Errore 500')
  })

  it('has a generic message for unexpected errors', () => {
    expect(errorMessage(new Error('x'))).toBe('Errore inatteso')
  })
})
