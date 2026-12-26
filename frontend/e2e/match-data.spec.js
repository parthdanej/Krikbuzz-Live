import { expect, test } from '@playwright/test'

test('home page displays the match data provided by the backend', async ({ page }) => {
  await page.goto('/')

  await expect(page.getByRole('heading', { name: 'Match centre' })).toBeVisible()
  await expect(page.getByText('India', { exact: true })).toBeVisible()
  await expect(page.getByText('Australia', { exact: true })).toBeVisible()
  await expect(page.getByRole('link', { name: 'Open match centre' })).toHaveAttribute(
    'href',
    '/matches/demo',
  )
})
