import { Component, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import { EmployeeService } from '../../../services/employee.service';
import { Employee } from '../../../models/employee.model';
import { ShiftsApiService } from '../../../services/shifts.service';
import { DayOfWeek, ShiftType } from '../../../models/shift.model';

@Component({
  selector: 'app-shift-settings',
  templateUrl: './shift-settings.html',
  styleUrls: ['./shift-settings.css'],
  standalone: false
})
export class ShiftSettings implements OnInit {
  loading = false;
  saving = false;
  employees: Employee[] = [];

  days: { key: DayOfWeek; label: string }[] = [
    { key: 'MONDAY', label: 'Ponedeljak' },
    { key: 'TUESDAY', label: 'Utorak' },
    { key: 'WEDNESDAY', label: 'Sreda' },
    { key: 'THURSDAY', label: 'Četvrtak' },
    { key: 'FRIDAY', label: 'Petak' },
    { key: 'SATURDAY', label: 'Subota' },
    { key: 'SUNDAY', label: 'Nedelja' },
  ];

  shiftOptions: { value: ShiftType; label: string }[] = [
    { value: 'FIRST_SHIFT', label: 'Prva' },
    { value: 'SECOND_SHIFT', label: 'Druga' },
    { value: 'BOTH_SHIFT', label: 'Obe smene' },
    { value: 'NOT_WORKING', label: 'Ne radi' },
  ];

  // grid map: employeeId -> dayOfWeek -> shift
  grid: Record<string, Partial<Record<DayOfWeek, ShiftType>>> = {};

  constructor(
    private employeeService: EmployeeService,
    private shiftsApi: ShiftsApiService
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;

    this.employeeService.getAll().subscribe({
      next: (emps) => {
        this.employees = emps ?? [];
        // init grid
        this.employees.forEach(e => {
          if (!e.id) return;
          this.grid[e.id] = {};
          this.days.forEach(d => (this.grid[e.id!][d.key] = 'NOT_WORKING'));
        });

        // fetch shifts for all days (7 calls)
        const calls = this.days.map(d => this.shiftsApi.getForDay(d.key));
        forkJoin(calls).subscribe({
          next: (results) => {
            // results[i] corresponds to days[i]
            results.forEach((list, idx) => {
              const dayKey = this.days[idx].key;
              (list ?? []).forEach(sa => {
                const empId = sa.employeeId;
                if (!this.grid[empId]) this.grid[empId] = {};
                this.grid[empId][dayKey] = sa.shift;
              });
            });
            this.loading = false;
          },
          error: () => (this.loading = false)
        });
      },
      error: () => (this.loading = false)
    });
  }

  getShift(empId: string, day: DayOfWeek): ShiftType {
    return (this.grid[empId]?.[day] ?? 'NOT_WORKING') as ShiftType;
  }

  setLocal(empId: string, day: DayOfWeek, shift: ShiftType) {
    if (!this.grid[empId]) this.grid[empId] = {};
    this.grid[empId][day] = shift;
  }

  onChange(empId: string, day: DayOfWeek, value: string) {
    const prev = this.getShift(empId, day);
    const shift = value as ShiftType;

    this.setLocal(empId, day, shift);

    this.saving = true;
    this.shiftsApi.setShift(empId, day, shift).subscribe({
      next: () => (this.saving = false),
      error: () => {
        // vrati na staro ako backend nije sačuvao
        this.setLocal(empId, day, prev);
        this.saving = false;
        alert('Greška pri čuvanju smene.');
      }
    });
  }
}
