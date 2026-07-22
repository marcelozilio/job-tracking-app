import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { Router } from '@angular/router';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { DurationPipe } from '../../../shared/pipes/duration.pipe';
import { ExecutionService } from '../../../core/services/execution.service';
import { JobService } from '../../../core/services/job.service';
import { Job } from '../../../core/models/job.model';
import { JobExecution, PagedResponse } from '../../../core/models/execution.model';

@Component({
  selector: 'app-execution-list',
  standalone: true,
  imports: [
    FormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatTableModule,
    MatPaginatorModule,
    MatProgressSpinnerModule,
    MatTooltipModule,
    StatusBadgeComponent,
    DurationPipe,
    DatePipe,
  ],
  templateUrl: './execution-list.component.html',
})
export class ExecutionListComponent implements OnInit {
  private executionService = inject(ExecutionService);
  private jobService       = inject(JobService);
  private router           = inject(Router);

  jobs        = signal<Job[]>([]);
  selectedJob = signal<string>('');
  startDate   = signal<string>(this.defaultStart());
  endDate     = signal<string>(this.today());
  page        = signal(0);
  pageSize    = signal(20);

  result    = signal<PagedResponse<JobExecution> | null>(null);
  isLoading = signal(false);
  error     = signal<string | null>(null);

  displayedColumns = ['status', 'jobExecutionId', 'createTime', 'startTime', 'duration', 'exitCode', 'actions'];
  executions = computed(() => this.result()?.content ?? []);
  total      = computed(() => this.result()?.totalElements ?? 0);

  ngOnInit(): void {
    this.jobService.listJobs().subscribe({
      next: jobs => this.jobs.set(jobs),
      error: () => {},
    });
  }

  search(): void {
    if (!this.selectedJob()) return;
    this.page.set(0);
    this.doSearch();
  }

  onPageChange(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.doSearch();
  }

  openDetail(exec: JobExecution): void {
    this.router.navigate(['/executions', this.selectedJob(), exec.jobExecutionId]);
  }

  private doSearch(): void {
    this.isLoading.set(true);
    this.error.set(null);
    this.executionService
      .listExecutions(this.selectedJob(), this.startDate(), this.endDate(), this.page(), this.pageSize())
      .subscribe({
        next: data => { this.result.set(data); this.isLoading.set(false); },
        error: () => { this.error.set('Erro ao consultar execuções.'); this.isLoading.set(false); },
      });
  }

  private today(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }
  private defaultStart(): string {
    const d = new Date();
    d.setDate(d.getDate() - 6);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }
}
