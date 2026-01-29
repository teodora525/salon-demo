import { Component } from '@angular/core';
import { forkJoin } from 'rxjs';
import { ReportsApiService } from '../../services/reports.service';
import {
  DailyRevenueDto,
  EmployeeReservationCountDto,
  ServiceRevenueDto,
  MonthlyRevenueDto,
  EmployeePerformanceDto,
  PaymentMethodStatsDto, KpiDto
} from '../../models/reports.model';

function isoToday(): string {
  const d = new Date();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mm}-${dd}`;
}

function isoDaysAgo(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() - days);
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mm}-${dd}`;
}

@Component({
  selector: 'app-reports',
  templateUrl: './reports.html',
  styleUrls: ['./reports.css'],
  standalone: false
})
export class ReportsComponent {
  from = isoDaysAgo(30);
  to = isoToday();

  loading = false;
  error: string | null = null;

  daily: DailyRevenueDto[] = [];
  byEmployee: EmployeeReservationCountDto[] = [];
  byService: ServiceRevenueDto[] = [];
  monthly: MonthlyRevenueDto[] = [];
  performance: EmployeePerformanceDto[] = [];
  payments: PaymentMethodStatsDto[] = [];

  kpi: KpiDto | null = null;

  constructor(private api: ReportsApiService) {}

  load() {
    this.error = null;

    if (!this.from || !this.to) {
      this.error = 'Izaberi datum OD i DO.';
      return;
    }
    if (this.to < this.from) {
      this.error = 'Datum DO ne sme biti pre datuma OD.';
      return;
    }

    this.loading = true;

    forkJoin({
      daily: this.api.dailyRevenue(this.from, this.to),
      byEmployee: this.api.reservationsByEmployee(this.from, this.to),
      byService: this.api.revenueByService(this.from, this.to),
      monthly: this.api.monthlyRevenue(this.from, this.to),
      performance: this.api.employeePerformance(this.from, this.to),
      payments: this.api.paymentMethods(this.from, this.to),
      kpi: this.api.kpi(this.from, this.to),
    }).subscribe({
      next: (res) => {
        this.daily = res.daily ?? [];
        this.byEmployee = res.byEmployee ?? [];
        this.byService = res.byService ?? [];
        this.monthly = res.monthly ?? [];
        this.performance = res.performance ?? [];
        this.payments = res.payments ?? [];
        this.loading = false;
        this.kpi = res.kpi;

      },
      error: (err) => {
        this.loading = false;
        this.error = err?.error?.message || 'Greška pri učitavanju izveštaja.';
      }
    });
  }

  ngOnInit() {
    this.load();
  }

  money(n: number) {
    const val = Number.isFinite(n) ? n : 0;
    return new Intl.NumberFormat('sr-RS', { minimumFractionDigits: 0, maximumFractionDigits: 2 }).format(val);
  }

  monthLabel(y: number, m: number) {
    const d = new Date(y, m - 1, 1);
    return d.toLocaleString('sr-RS', { month: 'long', year: 'numeric' });
  }
}
