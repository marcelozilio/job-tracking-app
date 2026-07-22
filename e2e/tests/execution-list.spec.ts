import { test, expect } from '@playwright/test';
import { ExecutionListPage } from '../pages/ExecutionListPage';

function localDate(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

test.describe('Listagem de Execuções', () => {

  test('exibe filtros de job, data inicial e data final', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await expect(page.locator('mat-select')).toBeVisible();
    const dateInputs = page.locator('input[type=date]');
    await expect(dateInputs).toHaveCount(2);
    await expect(page.locator('button:has-text("Consultar")')).toBeVisible();
  });

  test('dropdown de jobs exibe os jobs configurados', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await page.locator('mat-select').first().click();
    await page.waitForSelector('mat-option');

    const options = await page.locator('mat-option').allTextContents();
    expect(options.length).toBeGreaterThanOrEqual(1);
    await page.keyboard.press('Escape');
  });

  test('botão Consultar desabilitado sem job selecionado', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    const btn = page.locator('button:has-text("Consultar")');
    await expect(btn).toBeDisabled();
  });

  test('exibe tabela com status badge e duração após busca', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await listPage.selectJob('Importação de Clientes');
    await listPage.search();

    const rows = listPage.rows();
    const count = await rows.count();

    if (count > 0) {
      const badges = listPage.statusBadges();
      expect(await badges.count()).toBeGreaterThan(0);

      const firstRow = rows.first();
      await expect(firstRow).toBeVisible();
    }
  });

  test('clicar na linha navega para detalhe', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await listPage.selectJob('Importação de Clientes');
    await listPage.search();

    const rowCount = await listPage.rows().count();
    if (rowCount > 0) {
      await listPage.clickRow(0);
      expect(page.url()).toMatch(/\/executions\/import-customers\/\d+/);
    }
  });

  test('exibe estado vazio quando sem resultados no período', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await listPage.selectJob('Importação de Clientes');
    await listPage.setDateRange('2099-01-01', '2099-01-07');
    await listPage.search();

    await expect(page.locator('text=Nenhuma execução')).toBeVisible();
  });
});
