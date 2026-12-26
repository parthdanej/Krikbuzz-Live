import { expect, test } from '@playwright/test'

test('anonymous users are redirected from FAN-only routes to sign in', async ({ page }) => {
  await page.goto('/matches/demo/predictions')

  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible()
})

test('invalid credentials are rejected without authenticating the user', async ({ page }) => {
  await page.goto('/login')
  await page.getByLabel('Email address').fill('quality-check@example.invalid')
  await page.getByLabel('Password').fill('invalid-password')
  await page.getByRole('button', { name: 'Sign in' }).click()

  await expect(page.getByRole('alert')).toContainText('Invalid email or password')
  await expect(page).toHaveURL(/\/login$/)
})
