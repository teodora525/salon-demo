import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ShiftOverrideDto, ShiftType } from '../models/shift-override.model';

@Injectable({ providedIn: 'root' })
export class ShiftOverridesApiService {
  private base = 'http://localhost:8080/api/shift-overrides';

  constructor(private http: HttpClient) {}

  list(employeeId: number, from: string, to: string): Observable<ShiftOverrideDto[]> {
    return this.http.get<ShiftOverrideDto[]>(
      `${this.base}?employeeId=${employeeId}&from=${from}&to=${to}`
    );
  }

  set(employeeId: number, date: string, shift: ShiftType): Observable<ShiftOverrideDto> {
    return this.http.put<ShiftOverrideDto>(
      `${this.base}/employee/${employeeId}?date=${date}&shift=${shift}`,
      {}
    );
  }

  delete(employeeId: number, date: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/employee/${employeeId}?date=${date}`);
  }

}
