import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { JobSummary } from '../models/execution.model';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class SummaryService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/api/tracking`;

  getSummary(date: string, jobKeys?: string[]): Observable<JobSummary[]> {
    let params = new HttpParams().set('date', date);
    if (jobKeys && jobKeys.length > 0) {
      params = params.set('jobs', jobKeys.join(','));
    }
    return this.http.get<JobSummary[]>(`${this.base}/summary`, { params });
  }
}
