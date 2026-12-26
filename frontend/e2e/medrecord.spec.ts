import { expect, test } from '@playwright/test';

test('MedRecord interoperable health record, consent, versioning, reload & responsive workflow', async ({ page }) => {
  const consoleErrors: string[] = [];
  const pageErrors: string[] = [];
  page.on('console', (m) => {
    if (m.type() === 'error') consoleErrors.push(m.text());
  });
  page.on('pageerror', (e) => pageErrors.push(e.message));

  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'MedRecord: Interoperable Health Records' })).toBeVisible();

  await page.getByRole('button', { name: 'Demo: Metro General (Custodian)' }).click();
  await expect(page.getByText('Patient Registry')).toBeVisible();

  // 1. Create a new patient
  const uniqueFamily = `E2E${Date.now().toString().slice(-5)}`;
  await page.locator('input[name="givenName"]').fill('Asha');
  await page.locator('input[name="familyName"]').fill(uniqueFamily);
  await page.getByRole('button', { name: 'Create FHIR Patient' }).click();
  await expect(page.getByText(`Asha ${uniqueFamily}`).first()).toBeVisible();

  // 2. Export FHIR R4 bundle & save new version
  await page.getByRole('button', { name: 'Export FHIR R4 Bundle' }).click();
  await expect(page.locator('pre.fhir-pre')).toContainText('"resourceType": "Bundle"');

  const note = `Playwright clinical verification ${uniqueFamily}`;
  await page.locator('input[name="changeNote"]').fill(note);
  await page.getByRole('button', { name: 'Save New Version' }).click();
  await expect(page.getByText(note).first()).toBeVisible();

  // 3. Grant & revoke consent
  await page.getByRole('button', { name: 'Grant Consent' }).click();
  await expect(page.getByText('Granted READ consent to ORG-CITY-CLINIC')).toBeVisible();
  await page.getByRole('button', { name: 'Revoke' }).first().click();
  await expect(page.getByText('Consent revoked')).toBeVisible();

  // 4. Reload persistence check
  await page.reload();
  await expect(page.getByText(`Asha ${uniqueFamily}`).first()).toBeVisible();

  // 5. Responsive viewports check
  for (const vp of [
    { name: 'desktop', width: 1440, height: 900 },
    { name: 'tablet', width: 768, height: 1024 },
    { name: 'mobile', width: 390, height: 844 },
  ]) {
    await page.setViewportSize({ width: vp.width, height: vp.height });
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
    expect(overflow).toBe(false);
    await page.screenshot({ path: `../test-results/remediated-${vp.name}.png`, fullPage: true });
  }

  expect(consoleErrors).toEqual([]);
  expect(pageErrors).toEqual([]);
});
