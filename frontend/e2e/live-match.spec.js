import { expect, test } from '@playwright/test'

test('renders live scoreboard and remains usable at a narrow mobile width', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 780 })
  await page.goto('/matches/demo')

  await expect(page.getByRole('heading', { name: 'India vs Australia' })).toBeVisible()
  await expect(page.getByRole('region', { name: 'Current match score' })).toBeVisible()
  await expect(page.getByText('Connected')).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Ball-by-ball' })).toBeVisible()

  const widths = await page.evaluate(() => ({
    viewport: document.documentElement.clientWidth,
    document: document.documentElement.scrollWidth,
  }))
  expect(widths.document).toBeLessThanOrEqual(widths.viewport)
})
