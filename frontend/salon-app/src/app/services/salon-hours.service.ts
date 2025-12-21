import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { SalonHoursDto } from '../models/salon-hours.model';

@Injectable({ providedIn: 'root' })
export class SalonHoursApiService {
  private baseUrl = 'http://localhost:8080/api/salon-hours';
  constructor(private http: HttpClient) {}

  getForDate(date: string): Observable<SalonHoursDto> {
    return this.http.get<SalonHoursDto>(`${this.baseUrl}?date=${date}`);
  }
}
