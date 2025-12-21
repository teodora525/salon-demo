import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DayOfWeek, ShiftAssignmentDto, ShiftType } from '../models/shift.model';

@Injectable({ providedIn: 'root' })
export class ShiftsApiService {
  private base = 'http://localhost:8080/api/shifts';

  constructor(private http: HttpClient) {}

  getForDay(dayOfWeek: DayOfWeek): Observable<ShiftAssignmentDto[]> {
    return this.http.get<ShiftAssignmentDto[]>(`${this.base}?dayOfWeek=${dayOfWeek}`);
  }

  setShift(employeeId: number, dayOfWeek: DayOfWeek, shift: ShiftType): Observable<ShiftAssignmentDto> {
    return this.http.put<ShiftAssignmentDto>(
      `${this.base}/employee/${employeeId}?dayOfWeek=${dayOfWeek}&shift=${shift}`,
      {}
    );
  }
}
