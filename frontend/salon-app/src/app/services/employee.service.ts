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

  constructor(private http: HttpClient) {}

  getAll(): Observable<Employee[]> {
    return this.http.get<Employee[]>(this.apiUrl);
  }

  getById(id: string): Observable<Employee> {
    return this.http.get<Employee>(`${this.apiUrl}/${id}`);
  }

  create(employee: Employee): Observable<Employee> {
    return this.http.post<Employee>(this.adminUrl, employee);
  }

  update(id: string, employee: Employee): Observable<Employee> {
    return this.http.put<Employee>(`${this.adminUrl}/${id}`, employee);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.adminUrl}/${id}`);
  }

  getDeactivated(): Observable<Employee[]> {
    return this.http.get<Employee[]>(`${this.adminUrl}/deactivated`);
  }

  reactivate(id: string): Observable<void> {
    return this.http.put<void>(`${this.adminUrl}/${id}/reactivate`, {});
  }

  getVacations(employeeId: string): Observable<VacationPeriod[]> {
    return this.http.get<VacationPeriod[]>(`${this.apiUrl}/${employeeId}/vacations`);
  }

  addVacation(employeeId: string, req: { startDate: string; endDate: string; note?: string }): Observable<VacationPeriod> {
    return this.http.post<VacationPeriod>(`/api/admin/employees/${employeeId}/vacations`, req);
  }

  deleteVacation(vacationId: string): Observable<void> {
    return this.http.delete<void>(`/api/admin/vacations/${vacationId}`);
  }

  getRoles(): EmployeeRole[] {
    return [
      EmployeeRole.ADMINISTRATOR,
      EmployeeRole.HAIRDRESSER,
      EmployeeRole.ASSISTANT_HAIRDRESSER
    ];
  }
}
