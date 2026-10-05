import { mount, RouterLinkStub } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import type { TaskCard as Card } from '@/api/types'
import TaskCard from '../task-card.vue'

function card(overrides: Partial<Card> = {}): Card {
  return {
    id: 7,
    title: 'Analisi',
    project: 'Demo',
    status: 'DA_FARE',
    day: '2026-10-02',
    latestNote: null,
    externalUrl: null,
    overdue: false,
    ...overrides,
  }
}

function render(overrides: Partial<Card> = {}) {
  return mount(TaskCard, {
    props: { card: card(overrides) },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

describe('task-card', () => {
  it('shows markup in the title as text', () => {
    const wrapper = render({ title: '<script>alert(1)</script>' })

    expect(wrapper.text()).toContain('<script>alert(1)</script>')
    expect(wrapper.find('script').exists()).toBe(false)
  })

  it('links the external task only for web URLs', () => {
    expect(render({ externalUrl: 'javascript:alert(1)' }).find('a[target="_blank"]').exists()).toBe(
      false,
    )
    const link = render({ externalUrl: 'https://gestionale.example/tasks/7' }).get('a[target="_blank"]')
    expect(link.attributes('href')).toBe('https://gestionale.example/tasks/7')
  })

  it('disables the status button of an unscheduled task', () => {
    expect(render({ status: 'NON_SCHEDULATO', day: null }).get('button').attributes()).toHaveProperty(
      'disabled',
    )
  })

  it('emits advance with the task id', async () => {
    const wrapper = render()

    await wrapper.get('button').trigger('click')

    expect(wrapper.emitted('advance')).toEqual([[7]])
  })

  it('truncates the latest note to 120 characters', () => {
    expect(render({ latestNote: 'x'.repeat(130) }).get('p').text()).toBe(`${'x'.repeat(117)}...`)
    expect(render({ latestNote: 'y'.repeat(120) }).get('p').text()).toBe('y'.repeat(120))
  })
})
