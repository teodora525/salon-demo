import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ReservationDto } from '../models/reservation.model';

@Injectable({ providedIn: 'root' })
export class ReservationApiService {
  private baseUrl = 'http://localhost:8080/api/reservations';

  constructor(private http: HttpClient) {}

  getDay(date: string): Observable<ReservationDto[]> {
    return this.http.get<ReservationDto[]>(`${this.baseUrl}/day?date=${date}`);
  }

  getById(id: number): Observable<ReservationDto> {
    return this.http.get<ReservationDto>(`${this.baseUrl}/${id}`);
  }

  create(dto: ReservationDto): Observable<ReservationDto> {
    return this.http.post<ReservationDto>(this.baseUrl, dto);
  }

  update(id: number, dto: ReservationDto): Observable<ReservationDto> {
    return this.http.put<ReservationDto>(`${this.baseUrl}/${id}`, dto);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  cancel(id: number) {
    return this.http.patch<ReservationDto>(`${this.baseUrl}/${id}/cancel`, {});
  }

  complete(id: number) {
    return this.http.patch<ReservationDto>(`${this.baseUrl}/${id}/complete`, {});
  }

  pay(id: number) {
    return this.http.patch<ReservationDto>(`${this.baseUrl}/${id}/pay`, {});
  }

  getEmployeeRange(employeeId: number, date: string) {
    return this.http.get<any>(`${this.baseUrl}/employee-range?employeeId=${employeeId}&date=${date}`);
  }
}
