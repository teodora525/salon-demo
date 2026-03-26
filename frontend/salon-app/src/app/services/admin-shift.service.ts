import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type ShiftType = 'FIRST_SHIFT' | 'SECOND_SHIFT' | 'BOTH_SHIFT' | 'NOT_WORKING';

export interface EmployeeShiftInfoDto {
  employeeId: string;
  name: string;
  shiftType: ShiftType;
  defaultAssignment: boolean;
}

export interface MonthViewDayDto {
  date: string;           // YYYY-MM-DD
  salonOpen: boolean;
  activeShifts: ShiftType;
  overridden: boolean;
  shift1Count: number;
  shift1Ideal: number;
  shift2Count: number;
  shift2Ideal: number;
  maxShift1: number;
  maxShift2: number;
  employeeShifts: EmployeeShiftInfoDto[];
  hasAppointments: boolean;
  firstShiftStart: string | null;
  firstShiftEnd: string | null;
  secondShiftStart: string | null;
  secondShiftEnd: string | null;
}

export interface DayOverrideRequest {
  dates: string[];
  salonStatus?: ShiftType | null;
  employeeShifts?: { employeeId: string; shiftType: ShiftType }[];
}

export interface CapacityConfig {
  maxWorkersShift1: number;
  maxWorkersShift2: number;
}

@Injectable({ providedIn: 'root' })
export class AdminShiftService {
  private base = '/api/schedule';

  constructor(private http: HttpClient) {}

  getMonthView(year: number, month: number): Observable<MonthViewDayDto[]> {
    return this.http.get<MonthViewDayDto[]>(`${this.base}/month-view`, {
      params: { year: String(year), month: String(month) }
    });
  }

  getDayView(date: string): Observable<MonthViewDayDto> {
    return this.http.get<MonthViewDayDto>(`${this.base}/day-view`, { params: { date } });
  }

  applyOverride(req: DayOverrideRequest): Observable<void> {
    return this.http.post<void>(`${this.base}/apply-override`, req);
  }

  resetDays(dates: string[]): Observable<void> {
    return this.http.post<void>(`${this.base}/reset`, dates);
  }

  checkConflicts(dates: string[]): Observable<string[]> {
    return this.http.post<string[]>(`${this.base}/conflicts`, dates);
  }

  getCapacity(): Observable<CapacityConfig> {
    return this.http.get<CapacityConfig>(`${this.base}/capacity`);
  }

  saveCapacity(cfg: CapacityConfig): Observable<CapacityConfig> {
    return this.http.post<CapacityConfig>(`${this.base}/capacity`, cfg);
  }
}
