import { mount, RouterLinkStub } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import type { OverdueView, TaskCard } from '@/api/types'
import OverduePanel from '../overdue-panel.vue'

const LATE: TaskCard = {
  id: 3,
  title: 'In ritardo',
  project: null,
  status: 'DA_FARE',
  day: '2026-09-30',
  latestNote: null,
  externalUrl: null,
  overdue: true,
}

function render(overdue: OverdueView) {
  return mount(OverduePanel, {
    props: { overdue },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

describe('overdue-panel', () => {
  it('moves to today on a working day', () => {
    const wrapper = render({ today: '2026-10-02', target: '2026-10-02', tasks: [LATE] })

    expect(wrapper.text()).toContain('Sposta a oggi')
    expect(wrapper.text()).toContain('mercoledì 30 settembre')
  })

  it('moves to Monday during the weekend', () => {
    const wrapper = render({ today: '2026-10-03', target: '2026-10-05', tasks: [LATE] })

    expect(wrapper.text()).toContain('Sposta a lunedì')
  })

  it('emits the task id, or null to move them all', async () => {
    const wrapper = render({ today: '2026-10-02', target: '2026-10-02', tasks: [LATE] })
    const [one, all] = wrapper.findAll('button')

    await one!.trigger('click')
    await all!.trigger('click')

    expect(wrapper.emitted('move')).toEqual([[3], [null]])
  })

  it('renders nothing without overdue tasks', () => {
    const wrapper = render({ today: '2026-10-02', target: '2026-10-02', tasks: [] })

    expect(wrapper.find('section').exists()).toBe(false)
  })
})
