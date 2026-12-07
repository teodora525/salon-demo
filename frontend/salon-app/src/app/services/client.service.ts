import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {Client, Gender} from '../models/client.model';
import {EmployeeRole} from '../models/employee.model';
import { ClientHistoryItemDto } from '../models/client-history-item.model';

@Injectable({
  providedIn: 'root'
})
export class ClientsService {

  private baseUrl = '/api/clients';

  constructor(private http: HttpClient) {}

  getAll(): Observable<Client[]> {
    return this.http.get<Client[]>(this.baseUrl);
  }

  getById(id: string): Observable<Client> {
    return this.http.get<Client>(`${this.baseUrl}/${id}`);
  }

  create(payload: Client): Observable<Client> {
    return this.http.post<Client>(this.baseUrl, payload);
  }

  update(id: string, payload: Client): Observable<Client> {
    return this.http.put<Client>(`${this.baseUrl}/${id}`, payload);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  getGender(): Gender[] {
    return [
      Gender.MALE,
      Gender.FEMALE,
    ];
  }

  getClientHistory(clientId: string, type: 'ALL' | 'SERVICE' | 'PRODUCT' = 'ALL'): Observable<ClientHistoryItemDto[]> {
    const params = new HttpParams().set('type', type);
    return this.http.get<ClientHistoryItemDto[]>(
      `${this.baseUrl}/${clientId}/history`,
      { params }
    );
  }

}
