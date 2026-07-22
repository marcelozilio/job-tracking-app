import { Page, Locator } from '@playwright/test';

export class ExecutionListPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto() {
    await this.page.goto('/executions', { waitUntil: 'networkidle' });
    await this.page.waitForTimeout(1000);
  }

  async selectJob(displayName: string) {
    await this.page.locator('mat-select').first().click();
    await this.page.waitForSelector('mat-option');
    await this.page.locator(`mat-option:has-text("${displayName}")`).click();
    await this.page.waitForTimeout(300);
  }

  async setDateRange(start: string, end: string) {
    const inputs = this.page.locator('input[type=date]');
    await inputs.nth(0).fill(start);
    await inputs.nth(1).fill(end);
  }

  async search() {
    await this.page.click('button:has-text("Consultar")');
    await this.page.waitForTimeout(2000);
  }

  rows(): Locator {
    return this.page.locator('tr[mat-row]');
  }

  async clickRow(index = 0) {
    await this.rows().nth(index).click();
    await this.page.waitForURL(/\/executions\/.+\/.+/);
    await this.page.waitForTimeout(1500);
  }

  statusBadges(): Locator {
    return this.page.locator('td .status-badge');
  }
}
