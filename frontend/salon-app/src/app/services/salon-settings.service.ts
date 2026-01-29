import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { SalonSettingsDto } from '../models/salon-settings.model';

@Injectable({ providedIn: 'root' })
export class SalonSettingsService {
  private baseUrl = 'http://localhost:8080/api/settings/salon';

  constructor(private http: HttpClient) {}

  get(): Observable<SalonSettingsDto> {
    return this.http.get<SalonSettingsDto>(this.baseUrl);
  }

  update(dto: SalonSettingsDto): Observable<SalonSettingsDto> {
    return this.http.put<SalonSettingsDto>(this.baseUrl, dto);
  }
}
