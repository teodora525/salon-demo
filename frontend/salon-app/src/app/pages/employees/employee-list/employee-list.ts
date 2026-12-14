import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { EmployeeService } from '../../../services/employee.service';
import { AuthService } from '../../../services/auth.service';
import { Employee, EmployeeRole } from '../../../models/employee.model';
import { EmployeeMini } from '../employee-vacation-modal/employee-vacation-modal';
import { roleLabel } from '../../../shared/label-maps';

@Component({
  selector: 'app-employee-list',
  templateUrl: './employee-list.html',
  styleUrls: ['./employee-list.css'],
  standalone: false
})
export class EmployeeList implements OnInit {
  loading = false;

  employees: Employee[] = [];
  filteredEmployees: Employee[] = [];

  q = '';
  roleFilter: EmployeeRole | 'ALL' = 'ALL';
  roles: EmployeeRole[] = [];

  roleLabel = roleLabel;

  vacationModalOpen = false;
  vacationEmployee: EmployeeMini | null = null;

  constructor(
    private service: EmployeeService,
    public auth: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.roles = this.service.getRoles();
    this.load();
  }

  load(): void {
    this.loading = true;
    this.service.getAll().subscribe({
      next: (data) => {
        this.employees = data ?? [];
        this.applyFilters();
        this.loading = false;
      },
      error: (err) => {
        console.error(err);
        this.loading = false;
      }
    });
  }

  add(): void {
    this.router.navigate(['/employees/new']);
  }

  edit(id: string): void {
    this.router.navigate(['/employees', id, 'edit']);
  }

  remove(id: string): void {
    if (!confirm('Da li ste sigurni da želite da deaktivirate ovog zaposlenog?')) return;
    this.service.delete(id).subscribe({
      next: () => {
        this.employees = this.employees.filter(e => e.id !== id);
        this.applyFilters();
      },
      error: (err) => {
        console.error(err);
        alert(err?.error?.message || 'Ne mogu da deaktiviram zaposlenog');
      }
    });
  }

  onSearchChange(value: string): void {
    this.q = value;
    this.applyFilters();
  }

  onRoleChange(value: string): void {
    this.roleFilter = (value as any) === 'ALL' ? 'ALL' : (value as EmployeeRole);
    this.applyFilters();
  }

  clearFilters(): void {
    this.q = '';
    this.roleFilter = 'ALL';
    this.applyFilters();
  }

  openVacations(e: Employee): void {
    this.vacationEmployee = { id: e.id!, firstName: e.firstName, lastName: e.lastName };
    this.vacationModalOpen = true;
  }

  private applyFilters(): void {
    const q = (this.q || '').trim().toLowerCase();

    this.filteredEmployees = this.employees.filter((e) => {
      const matchesRole =
        this.roleFilter === 'ALL' ? true : e.role === this.roleFilter;

      const hay =
        `${e.firstName ?? ''} ${e.lastName ?? ''} ${e.phoneNumber ?? ''}`.toLowerCase();

      const matchesSearch = q ? hay.includes(q) : true;

      return matchesRole && matchesSearch;
    });
  }
}
