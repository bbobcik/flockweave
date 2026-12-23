import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import App from '../App.vue'
import * as api from '../api'

vi.mock('../api', () => ({
  operator: vi.fn<typeof api.operator>(),
  login: vi.fn<typeof api.login>(),
  changePassword: vi.fn<typeof api.changePassword>(),
  logout: vi.fn<typeof api.logout>(),
  listProjects: vi.fn<typeof api.listProjects>(),
  listResearchers: vi.fn<typeof api.listResearchers>(),
  listEnrollments: vi.fn<typeof api.listEnrollments>(),
  listSessions: vi.fn<typeof api.listSessions>(),
  createProject: vi.fn<typeof api.createProject>(),
  createResearcher: vi.fn<typeof api.createResearcher>(),
  addMember: vi.fn<typeof api.addMember>(),
  approve: vi.fn<typeof api.approve>(),
  revoke: vi.fn<typeof api.revoke>(),
}))

describe('operator workflow', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(api.operator).mockResolvedValue('admin')
    vi.mocked(api.listProjects).mockResolvedValue([{ id: 'p', name: 'Red', researcherIds: ['r'] }])
    vi.mocked(api.listResearchers).mockResolvedValue([{ id: 'r', name: 'A' }])
    vi.mocked(api.listEnrollments).mockResolvedValue([
      { id: 'pairing', label: 'Codex', expiresAt: '2099-01-01T00:00:00Z' },
    ])
    vi.mocked(api.listSessions).mockResolvedValue([])
  })
  it('keeps administration closed until the operator signs in with the replacement', async () => {
    vi.mocked(api.operator).mockResolvedValue('setup')
    const wrapper = mount(App)
    await flushPromises()
    const inputs = wrapper.findAll('input')
    await inputs[0]!.setValue('first-password')
    await inputs[1]!.setValue('another-password')
    await wrapper.get('form').trigger('submit')
    expect(api.changePassword).not.toHaveBeenCalled()
    await inputs[1]!.setValue('first-password')
    await wrapper.get('form').trigger('submit')
    await flushPromises()
    expect(api.changePassword).toHaveBeenCalledWith('first-password')
    expect(api.listProjects).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('Sign in')
  })
  it('shows the current members alongside their project', async () => {
    const wrapper = mount(App)
    await flushPromises()
    expect(wrapper.get('li').text()).toContain('Red')
    expect(wrapper.get('li').text()).toContain('A')
  })
  it('refreshes a stale approval and reports the failure', async () => {
    vi.mocked(api.approve).mockRejectedValue(new Error('Approval failed. Refresh and try again.'))
    const wrapper = mount(App)
    await flushPromises()
    const section = wrapper
      .findAll('section')
      .find((item) => item.text().includes('Enrollment requests'))!
    const selects = section.findAll('select')
    await selects[0]!.setValue('p')
    await selects[1]!.setValue('r')
    vi.mocked(api.listEnrollments).mockResolvedValue([])
    await section.find('button').trigger('click')
    await flushPromises()
    expect(api.approve).toHaveBeenCalledWith('pairing', 'r', 'p')
    expect(wrapper.get('[role="alert"]').text()).toContain('Approval failed')
    expect(wrapper.text()).not.toContain('pairing')
  })
  it('shows a loading failure without presenting empty lists', async () => {
    vi.mocked(api.listProjects).mockRejectedValue(new Error('Projects unavailable. Try again.'))
    const wrapper = mount(App)
    await flushPromises()
    expect(wrapper.get('[role="alert"]').text()).toContain('Projects unavailable')
    expect(wrapper.text()).not.toContain('Enrollment requests')
    expect(wrapper.text()).toContain('Refresh')
  })
})
