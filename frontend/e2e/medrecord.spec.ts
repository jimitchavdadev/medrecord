import { expect, test } from '@playwright/test';

test('MedRecord interoperable health record workflow', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'MedRecord: Interoperable Health Records' })).toBeVisible();

  await page.getByRole('button', { name: 'Demo: Metro General (Custodian)' }).click();
  await expect(page.getByText('Patient Registry')).toBeVisible();

  await page.getByRole('button', { name: 'Export FHIR R4 Bundle' }).click();
  await expect(page.locator('pre.fhir-pre')).toContainText('"resourceType": "Bundle"');

  await page.locator('input[name="changeNote"]').fill('Playwright clinical verification');
  await page.getByRole('button', { name: 'Save New Version' }).click();
  await expect(page.getByText('Playwright clinical verification').first()).toBeVisible();
});
