import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import EnrollmentView from '../EnrollmentView.vue'

describe('EnrollmentView', () => {
  it('keeps approval choices separate and offers only project members', async () => {
    const wrapper = mount(EnrollmentView, {
      props: {
        enrollments: [
          { id: 'one', label: 'First', expiresAt: '2099-01-01T00:00:00Z' },
          { id: 'two', label: 'Second', expiresAt: '2099-01-01T00:00:00Z' },
        ],
        sessions: [],
        projects: [{ id: 'p', name: 'Red', researcherIds: ['r'] }],
        researchers: [
          { id: 'r', name: 'A' },
          { id: 'other', name: 'B' },
        ],
        busy: false,
      },
    })
    const cards = wrapper.findAll('article')
    const first = cards[0]!,
      second = cards[1]!
    await first.findAll('select')[0]!.setValue('p')
    expect(first.findAll('select')[1]!.text()).toContain('A')
    expect(first.findAll('select')[1]!.text()).not.toContain('B')
    await first.findAll('select')[1]!.setValue('r')
    expect(first.find('button').attributes('disabled')).toBeUndefined()
    expect(second.find('button').attributes('disabled')).toBeDefined()
    await first.find('button').trigger('click')
    expect(wrapper.emitted('approve')?.[0]).toEqual(['one', 'r', 'p'])
    expect(wrapper.text()).toContain('one')
  })
  it('distinguishes expired requests and revoked sessions', () => {
    const wrapper = mount(EnrollmentView, {
      props: {
        enrollments: [{ id: 'old', label: 'Old', expiresAt: '2000-01-01T00:00:00Z' }],
        projects: [],
        researchers: [],
        busy: false,
        sessions: [
          {
            id: 'full-session-id',
            label: 'Codex',
            projectId: 'p',
            researcherId: 'r',
            createdAt: '2026-01-01T00:00:00Z',
            revoked: true,
          },
        ],
      },
    })
    expect(wrapper.text()).toContain('Expired')
    expect(wrapper.text()).toContain('Revoked')
    expect(wrapper.text()).toContain('full-session-id')
    expect(wrapper.find('button').exists()).toBe(false)
  })
})
