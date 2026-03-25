import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DayOfWeek, ShiftAssignmentDto, ShiftType } from '../models/shift.model';

@Injectable({ providedIn: 'root' })
export class ShiftsApiService {
  private base = '/api/shifts';

  constructor(private http: HttpClient) {}

  getForDay(dayOfWeek: DayOfWeek): Observable<ShiftAssignmentDto[]> {
    return this.http.get<ShiftAssignmentDto[]>(`${this.base}?dayOfWeek=${dayOfWeek}`);
  }

  setShift(employeeId: number | string, dayOfWeek: DayOfWeek, shift: ShiftType): Observable<any> {
    return this.http.post<any>(`${this.base}/assignments`, {
      employeeId,
      dayOfWeek,
      shiftType: shift
    });
  }

  getAllAssignments(): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/assignments`);
  }

  getAssignments(employeeId: string | number): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/assignments/${employeeId}`);
  }

  getEffectiveShift(employeeId: number | string, date: string): Observable<ShiftType> {
    // date in format YYYY-MM-DD
    return this.http.get<ShiftType>(`${this.base}/effective/${employeeId}?date=${date}`, { responseType: 'text' as any });
  }
}
