import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { EmployeeService } from '../../../services/employee.service';
import { Employee } from '../../../models/employee.model';

@Component({
  selector: 'app-employee-list',
  templateUrl: './employee-list.html',
  styleUrls: ['./employee-list.css'],
  standalone: false
})
export class EmployeeList implements OnInit {
  employees: Employee[] = [];
  loading = false;

  constructor(
    private service: EmployeeService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.service.getAll().subscribe({
      next: (data) => { this.employees = data; this.loading = false; },
      error: (err) => { console.error(err); this.loading = false; }
    });
  }

  add(): void {
    this.router.navigate(['/employees/new']);
  }

  edit(id?: number): void {
    if (!id) return;
    this.router.navigate(['/employees', id]);
  }

  remove(id?: number): void {
    if (!id) return;
    if (!confirm('Da li ste sigurni da želite da obrišete zaposlenog?')) return;

    this.service.delete(id).subscribe({
      next: () => this.load(),
      error: (err) => console.error(err)
    });
  }

  roleLabel(role: string): string {
    if (role === 'ADMIN') return 'Admin';
    if (role === 'FRIZER') return 'Frizer';
    if (role === 'POMOCNI_FRIZER') return 'Pomoćni frizer';
    return role;
  }

  badgeClass(role: string): string {
    if (role === 'ADMIN') return 'badge badge-admin';
    if (role === 'FRIZER') return 'badge badge-frizer';
    return 'badge badge-helper';
  }
}
