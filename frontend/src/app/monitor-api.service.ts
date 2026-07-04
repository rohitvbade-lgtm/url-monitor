import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { HealthCheckHistoryItem, MonitoredUrl } from './monitor.models';

@Injectable({ providedIn: 'root' })
export class MonitorApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/urls';

  getUrls(): Observable<MonitoredUrl[]> {
    return this.http.get<MonitoredUrl[]>(this.baseUrl);
  }

  addUrl(url: string): Observable<MonitoredUrl> {
    return this.http.post<MonitoredUrl>(this.baseUrl, { url });
  }

  deleteUrl(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  checkNow(id: number): Observable<MonitoredUrl> {
    return this.http.post<MonitoredUrl>(`${this.baseUrl}/${id}/check-now`, {});
  }

  getHistory(id: number): Observable<HealthCheckHistoryItem[]> {
    return this.http.get<HealthCheckHistoryItem[]>(`${this.baseUrl}/${id}/history`);
  }
}
