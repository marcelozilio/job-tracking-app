import { Component, OnInit, inject, signal, input } from '@angular/core';
import { Router } from '@angular/router';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatTableModule } from '@angular/material/table';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDividerModule } from '@angular/material/divider';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { DurationPipe } from '../../../shared/pipes/duration.pipe';
import { ExecutionService } from '../../../core/services/execution.service';
import { ExecutionDetail } from '../../../core/models/execution.model';

@Component({
  selector: 'app-execution-detail',
  standalone: true,
  imports: [
    DatePipe,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatExpansionModule,
    MatTableModule,
    MatProgressSpinnerModule,
    MatDividerModule,
    StatusBadgeComponent,
    DurationPipe,
    DatePipe,
    DecimalPipe,
  ],
  templateUrl: './execution-detail.component.html',
})
export class ExecutionDetailComponent implements OnInit {
  private executionService = inject(ExecutionService);
  private router           = inject(Router);

  // routed via withComponentInputBinding()
  jobKey         = input.required<string>();
  jobExecutionId = input.required<string>();

  detail    = signal<ExecutionDetail | null>(null);
  isLoading = signal(false);
  error     = signal<string | null>(null);

  stepColumns = ['stepName', 'status', 'readCount', 'writeCount', 'skipCount', 'duration'];

  ngOnInit(): void {
    this.isLoading.set(true);
    this.executionService.getDetail(this.jobKey(), +this.jobExecutionId()).subscribe({
      next: data => { this.detail.set(data); this.isLoading.set(false); },
      error: () => { this.error.set('Erro ao carregar detalhes da execução.'); this.isLoading.set(false); },
    });
  }

  goBack(): void {
    this.router.navigate(['/executions']);
  }
}
