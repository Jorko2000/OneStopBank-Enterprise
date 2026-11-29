import { test, expect } from '@playwright/test';
test('signed-out customer sees secure banking landing page', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByText('OneStopBank').first()).toBeVisible();
  await expect(page.getByRole('button', { name: /sign in securely/i })).toBeVisible();
  await expect(page.getByText(/illustrative preview/i)).toBeVisible();
});
