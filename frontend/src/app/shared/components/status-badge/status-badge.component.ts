import { Component, input, computed } from '@angular/core';
import { NormalizedStatus } from '../../../core/models/execution.model';

const STATUS_LABELS: Record<NormalizedStatus, string> = {
  SUCCESS: 'Sucesso',
  ERROR: 'Erro',
  RUNNING: 'Em Execução',
  STOPPED: 'Parado',
  ABANDONED: 'Abandonado',
  UNKNOWN: 'Desconhecido',
  NO_EXECUTION: 'Sem Execução',
};

@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `
    <span class="status-badge" [class]="cssClass()">{{ label() }}</span>
  `,
})
export class StatusBadgeComponent {
  status = input.required<NormalizedStatus>();

  cssClass = computed(() => `status-badge status-${this.status().toLowerCase()}`);
  label    = computed(() => STATUS_LABELS[this.status()] ?? this.status());
}
