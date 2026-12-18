import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  DayOfWeek,
  ShiftAssignmentDto,
  ShiftAssignmentUpsertRequest,
  ShiftDefinitionDto,
  ShiftDefinitionRequest,
  ShiftType
} from '../models/shift.model';

@Injectable({ providedIn: 'root' })
export class ShiftsApiService {
  private base = '/api/shifts';

  constructor(private http: HttpClient) {}

  // ── Shift Definitions (reusable templates) ──

  getDefinitions(): Observable<ShiftDefinitionDto[]> {
    return this.http.get<ShiftDefinitionDto[]>(`${this.base}/definitions`);
  }

  createDefinition(req: ShiftDefinitionRequest): Observable<ShiftDefinitionDto> {
    return this.http.post<ShiftDefinitionDto>(`${this.base}/definitions`, req);
  }

  updateDefinition(id: string, req: ShiftDefinitionRequest): Observable<ShiftDefinitionDto> {
    return this.http.put<ShiftDefinitionDto>(`${this.base}/definitions/${id}`, req);
  }

  deleteDefinition(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/definitions/${id}`);
  }

  // ── Weekly Assignments ──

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

  upsertAssignment(req: ShiftAssignmentUpsertRequest): Observable<ShiftAssignmentDto> {
    return this.http.post<ShiftAssignmentDto>(`${this.base}/assignments`, req);
  }

  getAllAssignments(): Observable<ShiftAssignmentDto[]> {
    return this.http.get<ShiftAssignmentDto[]>(`${this.base}/assignments`);
  }

  getAssignments(employeeId: string | number): Observable<ShiftAssignmentDto[]> {
    return this.http.get<ShiftAssignmentDto[]>(`${this.base}/assignments/${employeeId}`);
  }

  getEffectiveShift(employeeId: number | string, date: string): Observable<ShiftType> {
    return this.http.get<ShiftType>(`${this.base}/effective/${employeeId}?date=${date}`, { responseType: 'text' as any });
  }
}
