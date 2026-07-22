import { test, expect } from '@playwright/test';
import { ExecutionDetailPage } from '../pages/ExecutionDetailPage';
import { ExecutionListPage } from '../pages/ExecutionListPage';

test.describe('Detalhe da Execução', () => {

  test('exibe informações da execução e tabela de steps', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await listPage.selectJob('Importação de Clientes');
    await listPage.search();

    const rowCount = await listPage.rows().count();
    if (rowCount === 0) {
      test.skip();
      return;
    }

    await listPage.clickRow(0);

    const detailPage = new ExecutionDetailPage(page);
    await expect(detailPage.statusBadge).toBeVisible();
    await expect(page.locator('text=Detalhe da Execução')).toBeVisible();
    await expect(page.locator('mat-card-title:has-text("Importação de Clientes")')).toBeVisible();
  });

  test('exibe steps com contadores', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await listPage.selectJob('Importação de Clientes');
    await listPage.search();

    const rowCount = await listPage.rows().count();
    if (rowCount === 0) test.skip();

    await listPage.clickRow(0);

    const detailPage = new ExecutionDetailPage(page);
    const stepCount = await detailPage.stepRows.count();

    if (stepCount > 0) {
      await expect(page.getByRole('columnheader', { name: 'Lidos' })).toBeVisible();
      await expect(page.getByRole('columnheader', { name: 'Gravados' })).toBeVisible();
      await expect(page.getByRole('columnheader', { name: 'Pulados' })).toBeVisible();
      await expect(page.getByRole('columnheader', { name: 'Duração' })).toBeVisible();
    }
  });

  test('botão voltar retorna para listagem', async ({ page }) => {
    const listPage = new ExecutionListPage(page);
    await listPage.goto();

    await listPage.selectJob('Importação de Clientes');
    await listPage.search();

    const rowCount = await listPage.rows().count();
    if (rowCount === 0) test.skip();

    await listPage.clickRow(0);

    const detailPage = new ExecutionDetailPage(page);
    await detailPage.goBack();

    expect(page.url()).toContain('/executions');
    expect(page.url()).not.toMatch(/\/executions\/.+\//);
  });

  test('exibe erro para execução inexistente', async ({ page }) => {
    await page.goto('/executions/import-customers/99999', { waitUntil: 'networkidle' });
    await page.waitForTimeout(1500);

    await expect(page.locator('text=Erro ao carregar')).toBeVisible();
  });

  test('exibe erro para job inexistente', async ({ page }) => {
    await page.goto('/executions/job-que-nao-existe/1', { waitUntil: 'networkidle' });
    await page.waitForTimeout(1500);

    await expect(page.locator('text=Erro ao carregar')).toBeVisible();
  });
});
