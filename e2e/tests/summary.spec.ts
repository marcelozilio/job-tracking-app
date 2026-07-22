import { test, expect } from '@playwright/test';
import { SummaryPage } from '../pages/SummaryPage';

function localDate(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

test.describe('Resumo Diário', () => {

  test('abre na data de hoje com horário local', async ({ page }) => {
    const summaryPage = new SummaryPage(page);
    await summaryPage.goto();

    const dateValue = await page.inputValue('input[type=date]');
    expect(dateValue).toBe(localDate());
  });

  test('exibe toolbar com navegação', async ({ page }) => {
    await page.goto('/summary', { waitUntil: 'networkidle' });

    await expect(page.locator('mat-toolbar')).toContainText('Spring Batch Tracker');
    await expect(page.locator('a:has-text("Resumo Diário")')).toBeVisible();
    await expect(page.locator('a:has-text("Execuções")')).toBeVisible();
  });

  test('exibe cards de jobs com status badge', async ({ page }) => {
    const summaryPage = new SummaryPage(page);
    await summaryPage.goto();

    const badges = summaryPage.allBadges();
    const count = await badges.count();
    expect(count).toBeGreaterThanOrEqual(1);
  });

  test('exibe Sem Execução para data sem dados', async ({ page }) => {
    const summaryPage = new SummaryPage(page);
    await summaryPage.goto();

    await summaryPage.selectDate('2099-01-01');
    await summaryPage.refresh();

    const badges = summaryPage.allBadges();
    const texts = await badges.allTextContents();
    expect(texts.every(t => t.trim() === 'Sem Execução')).toBeTruthy();
  });

  test('filtra por job específico', async ({ page }) => {
    const summaryPage = new SummaryPage(page);
    await summaryPage.goto();

    await page.locator('mat-select').click();
    await page.waitForSelector('mat-option');
    await page.locator('mat-option').first().click();
    // Multiple select — close dropdown explicitly before clicking another element
    await page.keyboard.press('Escape');
    await page.locator('mat-select[aria-expanded="true"]').waitFor({ state: 'hidden' }).catch(() => {});
    await page.waitForTimeout(300);
    await summaryPage.refresh();

    const cards = await page.locator('.card-container mat-card').count();
    expect(cards).toBe(1);
  });

  test('redireciona de / para /summary', async ({ page }) => {
    await page.goto('/', { waitUntil: 'networkidle' });
    expect(page.url()).toContain('/summary');
  });
});
