import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ExecutionDetail, JobExecution, PagedResponse, StepExecution } from '../models/execution.model';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ExecutionService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/api/tracking`;

  listExecutions(
    jobKey: string,
    startDate: string,
    endDate: string,
    page = 0,
    size = 20,
  ): Observable<PagedResponse<JobExecution>> {
    const params = new HttpParams()
      .set('startDate', startDate)
      .set('endDate', endDate)
      .set('page', page)
      .set('size', size);
    return this.http.get<PagedResponse<JobExecution>>(
      `${this.base}/jobs/${jobKey}/executions`,
      { params },
    );
  }

  getDetail(jobKey: string, jobExecutionId: number): Observable<ExecutionDetail> {
    return this.http.get<ExecutionDetail>(
      `${this.base}/jobs/${jobKey}/executions/${jobExecutionId}`,
    );
  }

  listSteps(jobKey: string, jobExecutionId: number): Observable<StepExecution[]> {
    return this.http.get<StepExecution[]>(
      `${this.base}/jobs/${jobKey}/executions/${jobExecutionId}/steps`,
    );
  }
}
