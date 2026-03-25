import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { EmployeeService } from '../../../services/employee.service';
import { Employee, EmployeeRole } from '../../../models/employee.model';
import { EmployeeMini } from '../employee-vacation-modal/employee-vacation-modal';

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

  // UI state
  q = ''; // search text
  roleFilter: EmployeeRole | 'ALL' = 'ALL';
  roles: EmployeeRole[] = [];

  vacationModalOpen = false;
  vacationEmployee: EmployeeMini | null = null;

  pinModalOpen = false;
  pinInput = '';
  pinError: string | null = null;
  pinVerifying = false;
  confirmedPin = '';
  private pendingVacationEmployee: EmployeeMini | null = null;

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

  edit(id: string): void {
    this.router.navigate(['/employees', id, 'edit']);
  }

  remove(id: string): void {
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

  openVacations(e: Employee): void {
    this.pendingVacationEmployee = { id: e.id!, firstName: e.firstName, lastName: e.lastName };
    this.pinInput = '';
    this.pinError = null;
    this.pinModalOpen = true;
  }

  confirmPin(): void {
    const pin = (this.pinInput || '').trim();
    if (!pin) { this.pinError = 'Unesi šifru.'; return; }
    this.pinVerifying = true;
    this.pinError = null;
    this.service.verifyAdminPin(pin).subscribe({
      next: () => {
        this.confirmedPin = pin;
        this.pinVerifying = false;
        this.pinModalOpen = false;
        this.vacationEmployee = this.pendingVacationEmployee;
        this.vacationModalOpen = true;
        this.pendingVacationEmployee = null;
      },
      error: () => {
        this.pinError = 'Pogrešna šifra.';
        this.pinInput = '';
        this.pinVerifying = false;
      }
    });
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
