import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ReportsApiService } from '../../services/reports.service';
import {
  DailyRevenueDto,
  EmployeeReservationCountDto,
  ServiceRevenueDto,
  MonthlyRevenueDto,
  EmployeePerformanceDto,
  PaymentMethodStatsDto,
  KpiDto
} from '../../models/reports.model';
import { ReportPdfService } from '../../services/report-pdf.service';
import { paymentMethodLabel } from '../../shared/label-maps';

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

  dailyChartData: any = { labels: [], datasets: [{ data: [], label: 'Promet', tension: 0.35, fill: true }] };
  dailyChartOptions: any = { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } };

  employeeChartData: any = { labels: [], datasets: [{ data: [], label: 'Rezervacije' }] };
  employeeChartOptions: any = { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } };

  serviceChartData: any = { labels: [], datasets: [{ data: [], label: 'Prihod' }] };
  serviceChartOptions: any = { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } };

  paymentChartData: any = { labels: ['Keš', 'Kartica'], datasets: [{ data: [0, 0], label: 'RSD' }] };
  paymentChartOptions: any = { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } };

  chartKey = 0;

  // ===== LOCK (šifra pre prikaza izveštaja) =====
  locked = true;
  passwordInput = '';
  passwordError: string | null = null;
  passwordVerifying = false;

  paymentMethodLabel = paymentMethodLabel;

  constructor(private api: ReportsApiService, private pdf: ReportPdfService, private router: Router) {}

  ngOnInit() {
    // NE zovi load ovde, čekamo šifru
    // this.load();
  }

  unlock() {
    this.passwordError = null;

    const pin = (this.passwordInput || '').trim();
    if (!pin) {
      this.passwordError = 'Unesi šifru.';
      return;
    }

    this.passwordVerifying = true;
    this.api.verifyAdminPin(pin).subscribe({
      next: () => {
        this.api.adminPin = pin;
        this.locked = false;
        this.passwordInput = '';
        this.passwordVerifying = false;
        this.load();
      },
      error: () => {
        this.passwordError = 'Pogrešna šifra.';
        this.passwordInput = '';
        this.passwordVerifying = false;
      }
    });
  }

  lockAgain() {
    this.locked = true;
    this.api.adminPin = '';
    this.passwordInput = '';
    this.passwordError = null;
    this.daily = [];
    this.byEmployee = [];
    this.byService = [];
    this.monthly = [];
    this.performance = [];
    this.payments = [];
    this.kpi = null;
  }

  dismiss() {
    this.router.navigate(['/']);
  }

  load() {
    if (this.locked) return; // dodatna zaštita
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
        this.kpi = res.kpi ?? null;

        this.dailyChartData = {
          labels: this.daily.map(d => d.date),
          datasets: [{
            data: this.daily.map(d => d.total),
            label: 'Promet',
            tension: 0.35,
            fill: true,
            borderColor: '#8c4a6b',
            backgroundColor: 'rgba(140, 74, 107, 0.14)',
            pointBackgroundColor: '#8c4a6b'
          }]
        };

        this.employeeChartData = {
          labels: this.byEmployee.map(e => e.employeeName),
          datasets: [{
            data: this.byEmployee.map(e => e.count),
            label: 'Rezervacije',
            backgroundColor: 'rgba(140, 74, 107, 0.78)',
            borderColor: '#8c4a6b',
            borderRadius: 6
          }]
        };

        const topServices = [...this.byService].slice(0, 7);
        this.serviceChartData = {
          labels: topServices.map(s => s.serviceName),
          datasets: [{
            data: topServices.map(s => s.totalRevenue),
            label: 'Prihod',
            backgroundColor: 'rgba(201, 138, 114, 0.82)',
            borderColor: '#c98a72',
            borderRadius: 6
          }]
        };

        let cash = this.kpi?.cashRevenue ?? 0;
        let card = this.kpi?.cardRevenue ?? 0;

        if (!this.kpi) {
          for (const p of this.payments) {
            const m = (p.method || '').toUpperCase();
            if (m === 'CASH') cash = p.total;
            if (m === 'CARD') card = p.total;
          }
        }

        this.paymentChartData = {
          labels: ['Keš', 'Kartica'],
          datasets: [{
            data: [cash, card],
            label: 'RSD',
            backgroundColor: ['#8c4a6b', '#c98a72'],
            hoverBackgroundColor: ['#6e3552', '#b8765d']
          }]
        };

        this.chartKey++;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err?.error?.message || 'Greška pri učitavanju izveštaja.';
      }
    });
  }

  money(n: number) {
    const val = Number.isFinite(n) ? n : 0;
    return new Intl.NumberFormat('sr-RS', { minimumFractionDigits: 0, maximumFractionDigits: 2 }).format(val);
  }

  monthLabel(y: number, m: number) {
    const d = new Date(y, m - 1, 1);
    return d.toLocaleString('sr-RS', { month: 'long', year: 'numeric' });
  }

  printPdf() {
    if (this.locked) return;
    this.pdf.generateAndPrint({
      salonName: 'Studio Ivana Kika',
      from: this.from,
      to: this.to,
      prevFrom: (this as any).prevFrom,
      prevTo: (this as any).prevTo,
      kpi: this.kpi,
      prevKpi: (this as any).prevKpi,
      delta: (this as any).delta,
      daily: this.daily,
      byEmployee: this.byEmployee,
      byService: this.byService,
      monthly: this.monthly,
      performance: this.performance,
      payments: this.payments,
      money: (n) => this.money(n),
      monthLabel: (y, m) => this.monthLabel(y, m),
      pctLabel: (p) => (this as any).pctLabel ? (this as any).pctLabel(p) : `${p > 0 ? '+' : ''}${p.toFixed(1)}%`,
    });
  }
}
