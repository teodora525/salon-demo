import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Employee, EmployeeRole } from '../models/employee.model';
import { VacationPeriod } from '../models/vacation.model';

@Injectable({
  providedIn: 'root'
})
export class EmployeeService {

  private apiUrl = '/api/employees';
  private adminUrl = '/api/admin/employees';
  adminPin = '';

  constructor(private http: HttpClient) {}

  // ✅ svi zaposleni
  getAll(): Observable<Employee[]> {
    return this.http.get<Employee[]>(this.apiUrl);
  }

  // ✅ jedan zaposleni
  getById(id: string): Observable<Employee> {
    return this.http.get<Employee>(`${this.apiUrl}/${id}`);
  }

  // ✅ kreiranje (admin)
  create(employee: Employee, pin: string): Observable<Employee> {
    return this.http.post<Employee>(this.adminUrl, employee, { headers: { 'X-Admin-PIN': pin } });
  }

  // ✅ izmena (admin)
  update(id: string, employee: Employee, pin: string): Observable<Employee> {
    return this.http.put<Employee>(`${this.adminUrl}/${id}`, employee, { headers: { 'X-Admin-PIN': pin } });
  }

  // ✅ brisanje (admin)
  delete(id: string, pin: string): Observable<void> {
    return this.http.delete<void>(`${this.adminUrl}/${id}`, { headers: { 'X-Admin-PIN': pin } });
  }

  getDeactivated(pin: string): Observable<Employee[]> {
    return this.http.get<Employee[]>(`${this.adminUrl}/deactivated`, { headers: { 'X-Admin-PIN': pin } });
  }

  reactivate(id: string, pin: string): Observable<void> {
    return this.http.put<void>(`${this.adminUrl}/${id}/reactivate`, {}, { headers: { 'X-Admin-PIN': pin } });
  }

  verifyAdminPin(pin: string): Observable<void> {
    return this.http.get<void>('/api/admin/verify', { headers: { 'X-Admin-PIN': pin } });
  }

  getVacations(employeeId: string): Observable<VacationPeriod[]> {
    return this.http.get<VacationPeriod[]>(`${this.apiUrl}/${employeeId}/vacations`);
  }

  addVacation(employeeId: string, req: { startDate: string; endDate: string; note?: string }, pin: string): Observable<VacationPeriod> {
    return this.http.post<VacationPeriod>(`/api/admin/employees/${employeeId}/vacations`, req, { headers: { 'X-Admin-PIN': pin } });
  }

  deleteVacation(vacationId: string, pin: string): Observable<void> {
    return this.http.delete<void>(`/api/admin/vacations/${vacationId}`, { headers: { 'X-Admin-PIN': pin } });
  }

  getRoles(): EmployeeRole[] {
    return [
      EmployeeRole.ADMINISTRATOR,
      EmployeeRole.HAIRDRESSER,
      EmployeeRole.ASSISTANT_HAIRDRESSER
    ];
  }
}
