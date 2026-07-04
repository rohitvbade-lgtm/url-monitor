export interface HealthCheckSnapshot {
  statusCode: number | null;
  responseTimeMs: number;
  up: boolean;
  errorMessage: string | null;
  checkedAt: string;
}

export interface HealthCheckHistoryItem extends HealthCheckSnapshot {
  id: number;
}

export interface HealthCheckHistoryPage {
  items: HealthCheckHistoryItem[];
  nextCursor: string | null;
}

export interface MonitoredUrl {
  id: number;
  url: string;
  active: boolean;
  createdAt: string;
  latestHealthCheck: HealthCheckSnapshot | null;
}
