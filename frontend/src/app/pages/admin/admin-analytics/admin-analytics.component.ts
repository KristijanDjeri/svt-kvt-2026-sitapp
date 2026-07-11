import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectorRef,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
  inject
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Chart, ChartConfiguration, registerables } from 'chart.js';
import { AdminService } from '../../../core/services/admin.service';
import { AnalyticsGranularity, AnalyticsResponse } from '../../../core/models/analytics.model';
import { getApiErrorMessage } from '../../../core/utils/api-error.utils';

Chart.register(...registerables);

@Component({
  selector: 'app-admin-analytics',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './admin-analytics.component.html',
  styleUrl: './admin-analytics.component.css'
})
export class AdminAnalyticsComponent implements OnInit, OnDestroy {
  private readonly adminService = inject(AdminService);
  private readonly fb = inject(FormBuilder);
  private readonly cdr = inject(ChangeDetectorRef);

  @ViewChild('activityChart') activityChartRef?: ElementRef<HTMLCanvasElement>;

  readonly granularityOptions: { value: AnalyticsGranularity; label: string }[] = [
    { value: 'DAILY', label: 'Dnevno' },
    { value: 'WEEKLY', label: 'Nedeljno' },
    { value: 'MONTHLY', label: 'Mesečno' },
    { value: 'YEARLY', label: 'Godišnje' }
  ];

  form = this.fb.nonNullable.group({
    from: [this.defaultFromDate()],
    to: [this.defaultToDate()],
    granularity: ['DAILY' as AnalyticsGranularity]
  });

  analytics: AnalyticsResponse | null = null;
  loading = false;
  errorMessage = '';

  private chart: Chart | null = null;

  ngOnInit(): void {
    this.loadAnalytics();
  }

  ngOnDestroy(): void {
    this.destroyChart();
  }

  loadAnalytics(): void {
    const { from, to, granularity } = this.form.getRawValue();
    if (!from || !to) {
      return;
    }

    this.loading = true;
    this.errorMessage = '';

    this.adminService.getAnalytics(from, to, granularity).subscribe({
      next: (response) => {
        this.destroyChart();
        this.analytics = response;
        this.loading = false;
        // Canvas se kreira tek posle CD — render mora da sačeka ViewChild.
        this.cdr.detectChanges();
        this.renderChart();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = getApiErrorMessage(err, 'Učitavanje analitike nije uspelo');
        this.loading = false;
      }
    });
  }

  formatPeriodLabel(isoDate: string): string {
    const date = new Date(isoDate);
    const granularity = this.analytics?.granularity ?? 'DAILY';

    switch (granularity) {
      case 'YEARLY':
        return date.getUTCFullYear().toString();
      case 'MONTHLY':
        return date.toLocaleDateString('sr-RS', { month: 'short', year: 'numeric', timeZone: 'UTC' });
      case 'WEEKLY':
        return `Ned. ${date.toLocaleDateString('sr-RS', { day: '2-digit', month: '2-digit', timeZone: 'UTC' })}`;
      default:
        return date.toLocaleDateString('sr-RS', { day: '2-digit', month: '2-digit', timeZone: 'UTC' });
    }
  }

  private defaultFromDate(): string {
    const date = new Date();
    date.setUTCDate(date.getUTCDate() - 29);
    return date.toISOString().slice(0, 10);
  }

  private defaultToDate(): string {
    return new Date().toISOString().slice(0, 10);
  }

  private renderChart(): void {
    const canvas = this.activityChartRef?.nativeElement;
    if (!canvas || !this.analytics || this.analytics.timeSeries.length === 0) {
      return;
    }

    this.destroyChart();

    const labels = this.analytics.timeSeries.map((point) =>
      this.formatPeriodLabel(point.periodStart)
    );

    const config: ChartConfiguration<'line'> = {
      type: 'line',
      data: {
        labels,
        datasets: [
          {
            label: 'Poruke',
            data: this.analytics.timeSeries.map((point) => point.messages),
            borderColor: '#128c7e',
            backgroundColor: 'rgba(18, 140, 126, 0.15)',
            tension: 0.25,
            fill: false
          },
          {
            label: 'Registracije',
            data: this.analytics.timeSeries.map((point) => point.registeredUsers),
            borderColor: '#1e88e5',
            backgroundColor: 'rgba(30, 136, 229, 0.12)',
            tension: 0.25,
            fill: false
          },
          {
            label: 'Aktivni korisnici',
            data: this.analytics.timeSeries.map((point) => point.activeUsers),
            borderColor: '#f9a825',
            backgroundColor: 'rgba(249, 168, 37, 0.12)',
            tension: 0.25,
            fill: false
          },
          {
            label: 'Nove grupe',
            data: this.analytics.timeSeries.map((point) => point.groupsCreated),
            borderColor: '#8e24aa',
            backgroundColor: 'rgba(142, 36, 170, 0.12)',
            tension: 0.25,
            fill: false
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        interaction: {
          mode: 'index',
          intersect: false
        },
        plugins: {
          legend: {
            position: 'bottom'
          }
        },
        scales: {
          x: {
            ticks: {
              maxRotation: 45,
              autoSkip: true,
              maxTicksLimit: 12
            }
          },
          y: {
            beginAtZero: true,
            ticks: {
              precision: 0
            }
          }
        }
      }
    };

    this.chart = new Chart(canvas, config);
  }

  private destroyChart(): void {
    this.chart?.destroy();
    this.chart = null;
  }
}
