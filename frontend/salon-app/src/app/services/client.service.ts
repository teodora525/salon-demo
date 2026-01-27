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

  private baseUrl = 'http://localhost:8080/api/clients';

  constructor(private http: HttpClient) {}

  getAll(): Observable<Client[]> {
    return this.http.get<Client[]>(this.baseUrl);
  }

  getById(id: number): Observable<Client> {
    return this.http.get<Client>(`${this.baseUrl}/${id}`);
  }

  create(payload: Client): Observable<Client> {
    return this.http.post<Client>(this.baseUrl, payload);
  }

  update(id: number, payload: Client): Observable<Client> {
    return this.http.put<Client>(`${this.baseUrl}/${id}`, payload);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  getGender(): Gender[] {
    return [
      Gender.MUSKI,
      Gender.ZENSKI,
    ];
  }

  getClientHistory(clientId: number, type: 'ALL' | 'SERVICE' | 'PRODUCT' = 'ALL') {
    return this.http.get<ClientHistoryItemDto[]>(
      `${this.baseUrl}/${clientId}/history`,
      { params: { type } }
    );
}

}
