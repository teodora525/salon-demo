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

  constructor(private http: HttpClient) {}

  // ✅ svi zaposleni
  getAll(): Observable<Employee[]> {
    return this.http.get<Employee[]>(this.apiUrl);
  }

  // ✅ jedan zaposleni
  getById(id: string): Observable<Employee> {
    return this.http.get<Employee>(`${this.apiUrl}/${id}`);
  }

  // ✅ kreiranje
  create(employee: Employee): Observable<Employee> {
    return this.http.post<Employee>(this.apiUrl, employee);
  }

  // ✅ izmena
  update(id: string, employee: Employee): Observable<Employee> {
    return this.http.put<Employee>(`${this.apiUrl}/${id}`, employee);
  }

  // ✅ brisanje
  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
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
      EmployeeRole.ADMIN,
      EmployeeRole.FRIZER,
      EmployeeRole.POMOCNI_FRIZER
    ];
  }
}
