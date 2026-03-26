import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ShiftOverrideDto, ShiftType } from '../models/shift-override.model';

@Injectable({ providedIn: 'root' })
export class ShiftOverridesApiService {
  private base = '/api/shift-overrides';

  constructor(private http: HttpClient) {}

  private handleError(error: HttpErrorResponse) {
    console.error('An error occurred:', error.message);
    return throwError(() => new Error('Something bad happened; please try again later.'));
  }

  list(employeeId: number | string, from: string, to: string): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}?employeeId=${employeeId}&from=${from}&to=${to}`)
      .pipe(catchError(this.handleError));
  }

  listAll(from: string, to: string): Observable<any[]> {
    return this.http.get<any[]>(`/api/shifts/overrides?from=${from}&to=${to}`)
      .pipe(catchError(this.handleError));
  }

  set(employeeId: number | string, date: string, shift: ShiftType): Observable<any> {
    return this.http.post<any>(`/api/shifts/overrides`, { employeeId, date, shiftType: shift })
      .pipe(catchError(this.handleError));
  }

  delete(employeeId: number | string, date: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/employee/${employeeId}?date=${date}`)
      .pipe(catchError(this.handleError));
  }

}
