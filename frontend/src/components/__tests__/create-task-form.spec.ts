import { flushPromises, mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import type { NewTask } from '@/api/types'
import CreateTaskForm from '../create-task-form.vue'

function render(saved: boolean) {
  const save = vi.fn<(task: NewTask) => Promise<boolean>>().mockResolvedValue(saved)
  const wrapper = mount(CreateTaskForm, {
    props: { day: '2026-10-02', projects: ['Demo', 'Interno'], save },
  })
  const input = (label: string) => wrapper.get<HTMLInputElement>(`input[aria-label="${label}"]`)
  return { wrapper, save, input }
}

describe('create-task-form', () => {
  it('sends the fields and clears title and project after saving', async () => {
    const { wrapper, save, input } = render(true)

    await input('Titolo').setValue('Nuovo')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(save).toHaveBeenCalledWith({ title: 'Nuovo', project: null, day: '2026-10-02' })
    expect(input('Titolo').element.value).toBe('')
    expect(input('Giorno').element.value).toBe('2026-10-02')
  })

  it('keeps what was typed when saving fails', async () => {
    const { wrapper, input } = render(false)

    await input('Titolo').setValue('Nuovo')
    await input('Progetto').setValue('Demo')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(input('Titolo').element.value).toBe('Nuovo')
    expect(input('Progetto').element.value).toBe('Demo')
  })

  it('suggests the known projects', () => {
    const { wrapper, input } = render(true)

    const list = wrapper.get('datalist')
    expect(input('Progetto').attributes('list')).toBe(list.attributes('id'))
    expect(list.findAll('option').map((option) => option.attributes('value'))).toEqual([
      'Demo',
      'Interno',
    ])
  })
})
