import { Page, Locator } from '@playwright/test';

export class SummaryPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto() {
    await this.page.goto('/summary', { waitUntil: 'networkidle' });
    await this.page.waitForTimeout(1000);
  }

  async selectDate(date: string) {
    await this.page.fill('input[type=date]', date);
  }

  async refresh() {
    await this.page.click('button:has-text("Atualizar")');
    await this.page.waitForTimeout(1500);
  }

  badgeFor(jobKey: string): Locator {
    return this.page.locator(`mat-card:has-text("${jobKey}") .status-badge`);
  }

  cardFor(jobKey: string): Locator {
    return this.page.locator(`mat-card:has-text("${jobKey}")`);
  }

  get successCounter(): Locator {
    return this.page.locator('mat-card:has-text("Sucesso") div').first();
  }

  get errorCounter(): Locator {
    return this.page.locator('mat-card:has-text("Erro") div').first();
  }

  allBadges(): Locator {
    return this.page.locator('.status-badge');
  }
}
