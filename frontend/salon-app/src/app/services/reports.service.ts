import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  DailyRevenueDto,
  EmployeeReservationCountDto,
  ServiceRevenueDto,
  MonthlyRevenueDto,
  EmployeePerformanceDto,
  PaymentMethodStatsDto, KpiDto
} from '../models/reports.model';

@Injectable({ providedIn: 'root' })
export class ReportsApiService {
  private base = '/api/admin/reports';
  adminPin = '';

  constructor(private http: HttpClient) {}

  private params(from: string, to: string) {
    return new HttpParams().set('from', from).set('to', to);
  }

  private headers() {
    return { 'X-Admin-PIN': this.adminPin };
  }

  verifyAdminPin(pin: string): Observable<void> {
    return this.http.get<void>('/api/admin/verify', { headers: { 'X-Admin-PIN': pin } });
  }

  dailyRevenue(from: string, to: string): Observable<DailyRevenueDto[]> {
    return this.http.get<DailyRevenueDto[]>(`${this.base}/revenue/daily`, { params: this.params(from, to), headers: this.headers() });
  }

  reservationsByEmployee(from: string, to: string): Observable<EmployeeReservationCountDto[]> {
    return this.http.get<EmployeeReservationCountDto[]>(`${this.base}/reservations/by-employee`, { params: this.params(from, to), headers: this.headers() });
  }

  revenueByService(from: string, to: string): Observable<ServiceRevenueDto[]> {
    return this.http.get<ServiceRevenueDto[]>(`${this.base}/revenue/by-service`, { params: this.params(from, to), headers: this.headers() });
  }

  monthlyRevenue(from: string, to: string): Observable<MonthlyRevenueDto[]> {
    return this.http.get<MonthlyRevenueDto[]>(`${this.base}/revenue/monthly`, { params: this.params(from, to), headers: this.headers() });
  }

  employeePerformance(from: string, to: string): Observable<EmployeePerformanceDto[]> {
    return this.http.get<EmployeePerformanceDto[]>(`${this.base}/employees/performance`, { params: this.params(from, to), headers: this.headers() });
  }

  paymentMethods(from: string, to: string): Observable<PaymentMethodStatsDto[]> {
    return this.http.get<PaymentMethodStatsDto[]>(`${this.base}/payments/methods`, { params: this.params(from, to), headers: this.headers() });
  }

  kpi(from: string, to: string) {
    return this.http.get<KpiDto>(`${this.base}/kpi`, { params: this.params(from, to), headers: this.headers() });
  }
}
