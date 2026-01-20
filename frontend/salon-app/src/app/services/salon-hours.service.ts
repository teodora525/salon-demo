import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DayOfWeek, SalonHoursDto, SalonHoursUpsertDto } from '../models/salon-hours.model';

@Injectable({ providedIn: 'root' })
export class SalonHoursApiService {
  private base = 'http://localhost:8080/api/salon-hours';

  constructor(private http: HttpClient) {}

  // datum (uzima u obzir special day)
  getForDate(dateIso: string): Observable<SalonHoursDto> {
    return this.http.get<SalonHoursDto>(`${this.base}?date=${dateIso}`);
  }
}
