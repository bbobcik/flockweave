import { test, expect } from '@playwright/test'

test('approves a paired request and revokes a session', async ({ page }) => {
  let pending = true
  let revoked = false
  await page.route('**/api/**', async (route) => {
    const path = new URL(route.request().url()).pathname
    let body: unknown = []
    if (path === '/api/operator') body = { authenticated: true, csrfToken: 'test-token' }
    if (path === '/api/projects') body = [{ id: 'p', name: 'Red', researcherIds: ['r'] }]
    if (path === '/api/researchers') body = [{ id: 'r', name: 'A' }]
    if (path === '/api/enrollments')
      body = pending
        ? [{ id: 'pairing-id', label: 'Codex', expiresAt: '2099-01-01T00:00:00Z' }]
        : []
    if (path === '/api/sessions')
      body = [
        {
          id: 'session-id',
          label: 'Codex',
          projectId: 'p',
          researcherId: 'r',
          createdAt: '2026-01-01T00:00:00Z',
          revoked,
        },
      ]
    if (path.endsWith('/approve')) {
      pending = false
      await route.fulfill({ status: 204 })
      return
    }
    if (path.endsWith('/revoke')) {
      revoked = true
      await route.fulfill({ status: 204 })
      return
    }
    await route.fulfill({ json: body })
  })
  await page.goto('/')
  const request = page.locator('article').filter({ hasText: 'pairing-id' })
  await request.getByLabel('Project').selectOption('p')
  await request.getByLabel('Researcher').selectOption('r')
  await request.getByRole('button', { name: 'Approve' }).click()
  await expect(request).toHaveCount(0)
  const session = page.locator('article').filter({ hasText: 'session-id' })
  await session.getByRole('button', { name: 'Revoke' }).click()
  await expect(session).toContainText('Revoked')
})
