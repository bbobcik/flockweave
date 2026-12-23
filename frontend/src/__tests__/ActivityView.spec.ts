import { flushPromises, mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import ActivityView from '../ActivityView.vue'
import * as api from '../api'

vi.mock('../api', () => ({
  projectActivity: vi.fn<typeof api.projectActivity>(),
  supervision: vi.fn<typeof api.supervision>().mockResolvedValue([]),
}))
describe('activity monitoring', () => {
  it('shows presence, delivery and linked responses', async () => {
    vi.mocked(api.projectActivity).mockResolvedValue({
      participants: [
        { researcherId: 'a', name: 'A', online: true },
        { researcherId: 'b', name: 'B', online: false },
      ],
      messages: [
        {
          id: 'm1',
          senderId: 'a',
          recipientId: 'b',
          kind: 'REQUEST',
          urgent: true,
          createdAt: '2026-01-01T10:00:00Z',
        },
        {
          id: 'm2',
          senderId: 'b',
          recipientId: 'a',
          kind: 'RESPONSE',
          urgent: false,
          createdAt: '2026-01-01T10:01:00Z',
          deliveredAt: '2026-01-01T10:02:00Z',
          acknowledgedAt: '2026-01-01T10:03:00Z',
          replyTo: 'm1',
        },
      ],
    })
    const wrapper = mount(ActivityView, {
      props: { projects: [{ id: 'p', name: 'Red', researcherIds: ['a', 'b'] }] },
    })
    await wrapper.get('select').setValue('p')
    await flushPromises()
    expect(wrapper.text()).toContain('Online')
    expect(wrapper.text()).toContain('Offline')
    expect(wrapper.text()).toContain('Urgent')
    expect(wrapper.text()).toContain('Acknowledged')
    expect(wrapper.text()).toContain('Response to request')
    expect(wrapper.text()).toContain('Pending delivery')
  })
})

it('ignores a late response from a previously selected project', async () => {
  let finish!: (value: Awaited<ReturnType<typeof api.projectActivity>>) => void
  vi.mocked(api.projectActivity).mockImplementationOnce(
    () =>
      new Promise((resolve) => {
        finish = resolve
      }),
  )
  vi.mocked(api.projectActivity).mockResolvedValueOnce({
    participants: [{ researcherId: 'b', name: 'Blue member', online: true }],
    messages: [],
  })
  const wrapper = mount(ActivityView, {
    props: {
      projects: [
        { id: 'a', name: 'Red', researcherIds: [] },
        { id: 'b', name: 'Blue', researcherIds: [] },
      ],
    },
  })
  await wrapper.get('select').setValue('a')
  await wrapper.get('select').setValue('b')
  await flushPromises()
  finish({ participants: [{ researcherId: 'a', name: 'Red member', online: true }], messages: [] })
  await flushPromises()
  expect(wrapper.text()).toContain('Blue member')
  expect(wrapper.text()).not.toContain('Red member')
})

it('refreshes presence periodically and stops after unmount', async () => {
  vi.useFakeTimers()
  vi.mocked(api.projectActivity).mockReset().mockResolvedValue({ participants: [], messages: [] })
  const wrapper = mount(ActivityView, {
    props: { projects: [{ id: 'p', name: 'Red', researcherIds: [] }] },
  })
  await wrapper.get('select').setValue('p')
  await vi.advanceTimersByTimeAsync(30_000)
  expect(api.projectActivity).toHaveBeenCalledTimes(2)
  wrapper.unmount()
  await vi.advanceTimersByTimeAsync(30_000)
  expect(api.projectActivity).toHaveBeenCalledTimes(2)
  vi.useRealTimers()
})

it('refreshes only the selected project on live change and closes the stream', async () => {
  class Stream extends EventTarget {
    static instance: Stream
    onopen: (() => void) | null = null
    onerror: (() => void) | null = null
    close = vi.fn<() => void>()
    constructor() {
      super()
      Stream.instance = this
    }
  }
  vi.stubGlobal('EventSource', Stream)
  vi.mocked(api.projectActivity).mockReset().mockResolvedValue({ participants: [], messages: [] })
  const wrapper = mount(ActivityView, {
    props: { projects: [{ id: 'p', name: 'Red', researcherIds: [] }] },
  })
  await wrapper.get('select').setValue('p')
  await flushPromises()
  Stream.instance.dispatchEvent(new MessageEvent('changed', { data: 'other' }))
  expect(api.projectActivity).toHaveBeenCalledTimes(1)
  Stream.instance.dispatchEvent(new MessageEvent('changed', { data: 'p' }))
  await flushPromises()
  expect(api.projectActivity).toHaveBeenCalledTimes(2)
  wrapper.unmount()
  expect(Stream.instance.close).toHaveBeenCalledOnce()
  vi.unstubAllGlobals()
})
