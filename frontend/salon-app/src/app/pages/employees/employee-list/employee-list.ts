import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { EmployeeService } from '../../../services/employee.service';
import { Employee, EmployeeRole } from '../../../models/employee.model';

@Component({
  selector: 'app-employee-list',
  templateUrl: './employee-list.html',
  standalone: false
})
export class EmployeeList implements OnInit {
  loading = false;

  employees: Employee[] = [];
  filteredEmployees: Employee[] = [];

  // UI state
  q = ''; // search text
  roleFilter: EmployeeRole | 'ALL' = 'ALL';
  roles: EmployeeRole[] = [];

  constructor(
    private service: EmployeeService,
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

  edit(id: number): void {
    this.router.navigate(['/employees', id, 'edit']);
  }

  remove(id: number): void {
    if (!confirm('Deaktivirati zaposlenog?')) return;

    this.service.delete(id).subscribe({
      next: () => {
        this.employees = this.employees.filter(e => e.id !== id);
        this.applyFilters();
      },
      error: (err) => {
        console.error(err);
        alert('Ne mogu da deaktiviram zaposlenog');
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

  private applyFilters(): void {
    const q = (this.q || '').trim().toLowerCase();

    this.filteredEmployees = this.employees.filter((e) => {
      const matchesRole =
        this.roleFilter === 'ALL' ? true : e.role === this.roleFilter;

      const hay =
        `${e.name ?? ''} ${e.lastName ?? ''} ${e.phoneNumber ?? ''}`.toLowerCase();

      const matchesSearch = q ? hay.includes(q) : true;

      return matchesRole && matchesSearch;
    });
  }
}
