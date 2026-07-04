import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { interval, startWith, switchMap } from 'rxjs';
import { MonitorApiService } from './monitor-api.service';
import { HealthCheckHistoryItem, MonitoredUrl } from './monitor.models';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {
  private readonly api = inject(MonitorApiService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly refreshIntervalMs = 15000;

  readonly form = this.fb.nonNullable.group({
    url: ['', [Validators.required]]
  });

  urls: MonitoredUrl[] = [];
  history: HealthCheckHistoryItem[] = [];
  historyNextCursor: string | null = null;
  selectedUrlId: number | null = null;
  loadingUrls = true;
  submitting = false;
  loadingHistory = false;
  loadingMoreHistory = false;
  actionUrlId: number | null = null;
  formError = '';
  generalError = '';

  constructor() {
    interval(this.refreshIntervalMs).pipe(
      startWith(0),
      switchMap(() => this.api.getUrls()),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: (urls) => {
        this.loadingUrls = false;
        this.generalError = '';
        this.urls = urls;
        this.syncSelectedUrl();
      },
      error: (error: HttpErrorResponse) => {
        this.loadingUrls = false;
        this.generalError = this.extractErrorMessage(error, 'Unable to load monitored URLs.');
      }
    });
  }

  get selectedUrl(): MonitoredUrl | undefined {
    return this.urls.find((url) => url.id === this.selectedUrlId);
  }

  submitUrl(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const url = this.form.controls.url.value.trim();
    this.submitting = true;
    this.formError = '';

    this.api.addUrl(url).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (createdUrl) => {
        this.submitting = false;
        this.form.reset();
        this.form.controls.url.setValue('');
        this.upsertUrl(createdUrl);
        this.selectUrl(createdUrl);
      },
      error: (error: HttpErrorResponse) => {
        this.submitting = false;
        this.formError = this.extractErrorMessage(error, 'Unable to add URL.');
      }
    });
  }

  selectUrl(url: MonitoredUrl): void {
    this.selectedUrlId = url.id;
    this.loadHistory(url.id);
  }

  loadMoreHistory(): void {
    if (this.selectedUrlId === null || !this.historyNextCursor || this.loadingHistory || this.loadingMoreHistory) {
      return;
    }

    this.loadHistory(this.selectedUrlId, this.historyNextCursor, true);
  }

  runCheckNow(url: MonitoredUrl): void {
    this.actionUrlId = url.id;

    this.api.checkNow(url.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (updatedUrl) => {
        this.actionUrlId = null;
        this.upsertUrl(updatedUrl);
        if (this.selectedUrlId === updatedUrl.id) {
          this.loadHistory(updatedUrl.id);
        }
      },
      error: (error: HttpErrorResponse) => {
        this.actionUrlId = null;
        this.generalError = this.extractErrorMessage(error, 'Unable to run the health check.');
      }
    });
  }

  removeUrl(url: MonitoredUrl): void {
    if (!window.confirm(`Stop monitoring ${url.url}?`)) {
      return;
    }

    this.actionUrlId = url.id;
    this.api.deleteUrl(url.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.actionUrlId = null;
        this.urls = this.urls.filter((item) => item.id !== url.id);
        if (this.selectedUrlId === url.id) {
          this.selectedUrlId = null;
          this.history = [];
          this.historyNextCursor = null;
        }
      },
      error: (error: HttpErrorResponse) => {
        this.actionUrlId = null;
        this.generalError = this.extractErrorMessage(error, 'Unable to delete URL.');
      }
    });
  }

  formatStatus(url: MonitoredUrl): string {
    if (!url.latestHealthCheck) {
      return 'Pending';
    }

    return url.latestHealthCheck.up ? 'UP' : 'DOWN';
  }

  statusClass(url: MonitoredUrl): string {
    if (!url.latestHealthCheck) {
      return 'status pending';
    }

    return url.latestHealthCheck.up ? 'status up' : 'status down';
  }

  trackByUrlId(_: number, url: MonitoredUrl): number {
    return url.id;
  }

  private loadHistory(urlId: number, cursor: string | null = null, append = false): void {
    if (append) {
      this.loadingMoreHistory = true;
    } else {
      this.loadingHistory = true;
      this.history = [];
      this.historyNextCursor = null;
    }

    this.api.getHistory(urlId, cursor).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (page) => {
        this.loadingHistory = false;
        this.loadingMoreHistory = false;
        this.generalError = '';
        this.history = append ? [...this.history, ...page.items] : page.items;
        this.historyNextCursor = page.nextCursor;
      },
      error: (error: HttpErrorResponse) => {
        this.loadingHistory = false;
        this.loadingMoreHistory = false;
        this.generalError = this.extractErrorMessage(error, 'Unable to load health check history.');
      }
    });
  }

  private upsertUrl(updatedUrl: MonitoredUrl): void {
    const existingIndex = this.urls.findIndex((url) => url.id === updatedUrl.id);

    if (existingIndex >= 0) {
      this.urls = this.urls.map((url) => url.id === updatedUrl.id ? updatedUrl : url);
      return;
    }

    this.urls = [updatedUrl, ...this.urls];
  }

  private syncSelectedUrl(): void {
    if (this.selectedUrlId === null) {
      return;
    }

    const selectedStillExists = this.urls.some((url) => url.id === this.selectedUrlId);
    if (!selectedStillExists) {
      this.selectedUrlId = null;
      this.history = [];
      this.historyNextCursor = null;
      return;
    }

    this.loadHistory(this.selectedUrlId);
  }

  private extractErrorMessage(error: HttpErrorResponse, fallback: string): string {
    const body = error.error;

    if (body?.details?.length) {
      return body.details.join(' ');
    }

    if (typeof body?.message === 'string' && body.message.trim().length > 0) {
      return body.message;
    }

    return fallback;
  }
}
