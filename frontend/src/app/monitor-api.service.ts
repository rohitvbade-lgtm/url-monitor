import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { HealthCheckHistoryPage, MonitoredUrl } from './monitor.models';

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

  getHistory(id: number, cursor: string | null = null): Observable<HealthCheckHistoryPage> {
    const params = cursor ? new HttpParams().set('cursor', cursor) : undefined;
    return this.http.get<HealthCheckHistoryPage>(`${this.baseUrl}/${id}/history`, { params });
  }
}
