import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';
import { DurationPipe } from '../../shared/pipes/duration.pipe';
import { SummaryService } from '../../core/services/summary.service';
import { JobService } from '../../core/services/job.service';
import { Job } from '../../core/models/job.model';
import { JobSummary } from '../../core/models/execution.model';

@Component({
  selector: 'app-summary',
  standalone: true,
  imports: [
    FormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatTooltipModule,
    StatusBadgeComponent,
    DurationPipe,
  ],
  templateUrl: './summary.component.html',
})
export class SummaryComponent implements OnInit {
  private summaryService = inject(SummaryService);
  private jobService     = inject(JobService);

  jobs             = signal<Job[]>([]);
  selectedJobKeys  = signal<string[]>([]);
  selectedDate     = signal<string>(this.today());
  summary          = signal<JobSummary[]>([]);
  isLoading        = signal(false);
  error            = signal<string | null>(null);

  hasData     = computed(() => this.summary().length > 0);
  successCount = computed(() => this.summary().filter(j => j.normalizedStatus === 'SUCCESS').length);
  errorCount   = computed(() => this.summary().filter(j => j.normalizedStatus === 'ERROR').length);
  runningCount = computed(() => this.summary().filter(j => j.normalizedStatus === 'RUNNING').length);

  ngOnInit(): void {
    this.jobService.listJobs().subscribe({
      next: jobs => this.jobs.set(jobs),
      error: () => {},
    });
    this.load();
  }

  load(): void {
    this.isLoading.set(true);
    this.error.set(null);
    const keys = this.selectedJobKeys().length > 0 ? this.selectedJobKeys() : undefined;
    this.summaryService.getSummary(this.selectedDate(), keys).subscribe({
      next: data => { this.summary.set(data); this.isLoading.set(false); },
      error: () => { this.error.set('Erro ao carregar resumo. Verifique a conexão com a API.'); this.isLoading.set(false); },
    });
  }

  private today(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }
}
