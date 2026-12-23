import { flushPromises, mount } from '@vue/test-utils'
import { expect, it, vi } from 'vitest'
import SupervisionView from '../SupervisionView.vue'
import * as api from '../api'
vi.mock('../api', () => ({ supervision: vi.fn<typeof api.supervision>() }))
it('shows work, warnings, history and evidence', async () => {
  vi.mocked(api.supervision).mockResolvedValue([
    {
      id: 'm',
      title: 'Study',
      objective: 'Understand',
      lead: 'Ada',
      tasks: [
        {
          id: 't',
          title: 'Inspect',
          state: 'ACTIVE',
          priority: 1,
          holder: 'Bob',
          checkpointAt: '2020-01-01T00:00:00Z',
          escalated: true,
          history: ['Started'],
        },
      ],
      findings: [
        {
          id: 'f',
          statement: 'Result',
          scope: 'Study',
          category: 'FACT',
          number: 1,
          provenance: 'Review',
          decision: 'PENDING',
          objections: 1,
          evidence: 'Source',
        },
      ],
    },
  ])
  const wrapper = mount(SupervisionView, { props: { projectId: 'p' } })
  await flushPromises()
  expect(wrapper.text()).toContain('Overdue')
  expect(wrapper.text()).toContain('Escalated')
  expect(wrapper.text()).toContain('Started')
  expect(wrapper.text()).toContain('Source')
})
it('ignores a stale project response', async () => {
  let finish!: (value: Awaited<ReturnType<typeof api.supervision>>) => void
  vi.mocked(api.supervision)
    .mockReset()
    .mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          finish = resolve
        }),
    )
    .mockResolvedValueOnce([])
  const wrapper = mount(SupervisionView, { props: { projectId: 'a' } })
  await wrapper.setProps({ projectId: 'b' })
  await flushPromises()
  finish([{ id: 'old', title: 'Old', objective: '', lead: '', tasks: [], findings: [] }])
  await flushPromises()
  expect(wrapper.text()).not.toContain('Old')
  expect(wrapper.text()).toContain('No investigations yet')
})
