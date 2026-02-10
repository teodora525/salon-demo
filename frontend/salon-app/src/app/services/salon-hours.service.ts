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

  // WEEKLY template
  getWeekly(): Observable<Record<DayOfWeek, SalonHoursDto>> {
    return this.http.get<Record<DayOfWeek, SalonHoursDto>>(`${this.base}/weekly`);
  }

  updateWeekly(day: DayOfWeek, dto: SalonHoursUpsertDto): Observable<SalonHoursDto> {
    return this.http.put<SalonHoursDto>(`${this.base}/weekly/${day}`, dto);
  }

  upsertSpecial(dateIso: string, dto: SalonHoursUpsertDto): Observable<SalonHoursDto> {
    return this.http.post<SalonHoursDto>(`${this.base}/special?date=${dateIso}`, dto);
  }

  deleteSpecial(dateIso: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/special?date=${dateIso}`);
  }
}
