import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'summary',
    pathMatch: 'full',
  },
  {
    path: 'summary',
    loadComponent: () =>
      import('./features/summary/summary.component').then((m) => m.SummaryComponent),
  },
  {
    path: 'executions',
    loadComponent: () =>
      import('./features/executions/execution-list/execution-list.component').then(
        (m) => m.ExecutionListComponent,
      ),
  },
  {
    path: 'executions/:jobKey/:jobExecutionId',
    loadComponent: () =>
      import('./features/executions/execution-detail/execution-detail.component').then(
        (m) => m.ExecutionDetailComponent,
      ),
  },
];
