export type NormalizedStatus =
  | 'SUCCESS'
  | 'ERROR'
  | 'RUNNING'
  | 'STOPPED'
  | 'ABANDONED'
  | 'UNKNOWN'
  | 'NO_EXECUTION';

export interface JobExecution {
  jobExecutionId: number;
  jobInstanceId: number;
  jobName: string;
  displayName: string;
  status: string;
  normalizedStatus: NormalizedStatus;
  exitCode: string;
  exitMessage: string;
  createTime: string;
  startTime: string;
  endTime: string | null;
  durationSeconds: number | null;
  lastUpdated: string;
  possibleStuck: boolean;
}

export interface ExecutionDetail extends JobExecution {
  steps: StepExecution[];
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
}

export interface JobSummary {
  jobKey: string;
  displayName: string;
  lastExecutionId: number | null;
  status: string | null;
  normalizedStatus: NormalizedStatus;
  startTime: string | null;
  endTime: string | null;
  durationSeconds: number | null;
  possibleStuck: boolean;
  datasourceAvailable: boolean;
  executionCount: number;
}

export interface StepExecution {
  stepExecutionId: number;
  stepName: string;
  status: string;
  normalizedStatus: NormalizedStatus;
  exitCode: string;
  exitMessage: string;
  readCount: number;
  writeCount: number;
  commitCount: number;
  rollbackCount: number;
  readSkipCount: number;
  processSkipCount: number;
  writeSkipCount: number;
  filterCount: number;
  startTime: string;
  endTime: string | null;
  durationSeconds: number | null;
}

export interface DatasourceHealth {
  datasourceKey: string;
  status: 'UP' | 'DOWN';
  error?: string;
}
