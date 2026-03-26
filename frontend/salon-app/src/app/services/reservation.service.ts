import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ReservationDto } from '../models/reservation.model';

export interface BookingRequest {
  clientId: string;
  employeeId: string;
  serviceId: string;
  startTime: string;
  note?: string;
}

export interface UpdateRequest {
  clientId: string;
  employeeId: string;
  serviceId: string;
  startTime: string;
  durationMinutes: number;
  note?: string;
}

@Injectable({ providedIn: 'root' })
export class ReservationApiService {
  private baseUrl = '/api/appointments';

  constructor(private http: HttpClient) {}

  getDay(date: string): Observable<ReservationDto[]> {
    return this.http.get<ReservationDto[]>(`${this.baseUrl}?date=${date}`);
  }

  getById(id: string): Observable<ReservationDto> {
    return this.http.get<ReservationDto>(`${this.baseUrl}/${id}`);
  }

  create(req: BookingRequest): Observable<ReservationDto> {
    return this.http.post<ReservationDto>(this.baseUrl, req);
  }

  update(id: string, req: UpdateRequest): Observable<ReservationDto> {
    return this.http.put<ReservationDto>(`${this.baseUrl}/${id}`, req);
  }

  cancel(id: string): Observable<ReservationDto> {
    return this.http.patch<ReservationDto>(`${this.baseUrl}/${id}/cancel`, {});
  }

  complete(id: string): Observable<ReservationDto> {
    return this.http.patch<ReservationDto>(`${this.baseUrl}/${id}/complete-service`, {});
  }

  reassign(id: string, employeeId: string, startTime: string): Observable<ReservationDto> {
    return this.http.patch<ReservationDto>(
      `${this.baseUrl}/${id}/reassign?employeeId=${employeeId}&startTime=${encodeURIComponent(startTime)}`, {}
    );
  }

  reschedule(id: string, startTime: string): Observable<ReservationDto> {
    return this.http.patch<ReservationDto>(
      `${this.baseUrl}/${id}/reschedule?startTime=${encodeURIComponent(startTime)}`, {}
    );
  }

  adjustDuration(id: string, minutesDelta: number): Observable<ReservationDto> {
    return this.http.patch<ReservationDto>(
      `${this.baseUrl}/${id}/adjust-duration?minutesDelta=${minutesDelta}`, {}
    );
  }
}
