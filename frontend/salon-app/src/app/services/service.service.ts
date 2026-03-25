import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { SalonService } from '../models/service.model';

@Injectable({ providedIn: 'root' })
export class ServicesApiService {
  private baseUrl = '/api/services';

  constructor(private http: HttpClient) {}

  getAll(): Observable<SalonService[]> {
    return this.http.get<SalonService[]>(this.baseUrl);
  }

  getDeactivated(): Observable<SalonService[]> {
    return this.http.get<SalonService[]>(`${this.baseUrl}/deactivated`);
  }

  getById(id: string): Observable<SalonService> {
    return this.http.get<SalonService>(`${this.baseUrl}/${id}`);
  }

  create(dto: SalonService): Observable<SalonService> {
    return this.http.post<SalonService>(this.baseUrl, dto);
  }

  update(id: string, dto: SalonService): Observable<SalonService> {
    return this.http.put<SalonService>(`${this.baseUrl}/${id}`, dto);
  }

  reactivate(id: string): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/${id}/reactivate`, {});
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  hardDelete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}/hard`);
  }
}
