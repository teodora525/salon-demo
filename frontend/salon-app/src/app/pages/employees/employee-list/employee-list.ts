import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { EmployeeService } from '../../../services/employee.service';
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

  // UI state
  q = ''; // search text
  roleFilter: EmployeeRole | 'ALL' = 'ALL';
  roles: EmployeeRole[] = [];

  roleLabel = roleLabel;

  vacationModalOpen = false;
  vacationEmployee: EmployeeMini | null = null;

  pinModalOpen = false;
  pinInput = '';
  pinError: string | null = null;
  pinVerifying = false;
  confirmedPin = '';
  pinAction: 'add' | 'edit' | 'vacation' | 'delete' = 'vacation';
  private pendingVacationEmployee: EmployeeMini | null = null;
  private pendingDeleteId: string | null = null;
  private pendingEditId: string | null = null;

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
    this.pinAction = 'add';
    this.openPinModal();
  }

  edit(id: string): void {
    this.pendingEditId = id;
    this.pinAction = 'edit';
    this.openPinModal();
  }

  remove(id: string): void {
    this.pendingDeleteId = id;
    this.pinAction = 'delete';
    this.pinInput = '';
    this.pinError = null;
    this.pinModalOpen = true;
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
    this.pinAction = 'vacation';
    this.openPinModal();
  }

  dismissPin(): void {
    this.pinModalOpen = false;
    this.pendingDeleteId = null;
    this.pendingEditId = null;
    this.pendingVacationEmployee = null;
  }

  private openPinModal(): void {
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
        this.pinVerifying = false;
        this.pinModalOpen = false;
        this.service.adminPin = pin;

        if (this.pinAction === 'add') {
          this.router.navigate(['/employees/new']);
        } else if (this.pinAction === 'edit' && this.pendingEditId) {
          this.router.navigate(['/employees', this.pendingEditId, 'edit']);
          this.pendingEditId = null;
        } else if (this.pinAction === 'vacation') {
          this.confirmedPin = pin;
          this.vacationEmployee = this.pendingVacationEmployee;
          this.vacationModalOpen = true;
          this.pendingVacationEmployee = null;
        } else if (this.pinAction === 'delete' && this.pendingDeleteId) {
          this.executeDelete(this.pendingDeleteId, pin);
          this.pendingDeleteId = null;
        }
      },
      error: () => {
        this.pinError = 'Pogrešna šifra.';
        this.pinInput = '';
        this.pinVerifying = false;
      }
    });
  }

  private executeDelete(id: string, pin: string): void {
    this.service.delete(id, pin).subscribe({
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
