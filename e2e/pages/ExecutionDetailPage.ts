import { Page, Locator } from '@playwright/test';

export class ExecutionDetailPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto(jobKey: string, executionId: number) {
    await this.page.goto(`/executions/${jobKey}/${executionId}`, { waitUntil: 'networkidle' });
    await this.page.waitForTimeout(1500);
  }

  get statusBadge(): Locator {
    return this.page.locator('mat-card-content .status-badge').first();
  }

  get stepRows(): Locator {
    return this.page.locator('table[mat-table] tr[mat-row]');
  }

  get backButton(): Locator {
    return this.page.locator('button[mat-icon-button]').first();
  }

  get errorCard(): Locator {
    return this.page.locator('mat-card-content:has(mat-icon)');
  }

  async goBack() {
    await this.backButton.click();
    await this.page.waitForURL('**/executions');
  }
}
