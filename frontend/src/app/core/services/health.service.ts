import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DatasourceHealth } from '../models/execution.model';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class HealthService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/api/tracking`;

  checkDatasources(): Observable<DatasourceHealth[]> {
    return this.http.get<DatasourceHealth[]>(`${this.base}/health/datasources`);
  }
}
