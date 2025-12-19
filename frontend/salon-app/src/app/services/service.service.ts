import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { SalonService } from '../models/service.model';

@Injectable({ providedIn: 'root' })
export class ServicesApiService {
  private baseUrl = 'http://localhost:8080/api/services';

  constructor(private http: HttpClient) {}

  getAll(): Observable<SalonService[]> {
    return this.http.get<SalonService[]>(this.baseUrl);
  }

  getById(id: number): Observable<SalonService> {
    return this.http.get<SalonService>(`${this.baseUrl}/${id}`);
  }

  create(dto: SalonService): Observable<SalonService> {
    return this.http.post<SalonService>(this.baseUrl, dto);
  }

  update(id: number, dto: SalonService): Observable<SalonService> {
    return this.http.put<SalonService>(`${this.baseUrl}/${id}`, dto);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
