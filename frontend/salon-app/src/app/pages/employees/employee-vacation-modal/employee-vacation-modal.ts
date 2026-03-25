import { Component, EventEmitter, Input, OnChanges, Output } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { EmployeeService } from '../../../services/employee.service';
import { VacationPeriod } from '../../../models/vacation.model';

export interface EmployeeMini {
  id: string;
  firstName?: string;
  lastName?: string;
}

@Component({
  selector: 'app-employee-vacation-modal',
  templateUrl: './employee-vacation-modal.html',
  styleUrls: ['./employee-vacation-modal.css'],
  standalone: false
})
export class EmployeeVacationModalComponent implements OnChanges {
  @Input() open = false;
  @Input() employee!: EmployeeMini;
  @Input() adminPin = '';

  @Output() close = new EventEmitter<void>();

  loading = false;
  saving = false;
  error: string | null = null;

  vacations: VacationPeriod[] = [];
  showForm = false;
  form: FormGroup;

  today = new Date().toISOString().split('T')[0];

  constructor(private service: EmployeeService, private fb: FormBuilder) {
    this.form = this.fb.group({
      startDate: ['', Validators.required],
      endDate: ['', Validators.required],
      note: ['']
    });
  }

  ngOnChanges(): void {
    if (this.open && this.employee?.id) {
      this.load();
      this.showForm = false;
      this.form.reset();
      this.error = null;
    }
  }

  load(): void {
    this.loading = true;
    this.error = null;
    this.service.getVacations(this.employee.id).subscribe({
      next: (data) => {
        this.vacations = (data ?? []).sort((a, b) =>
          b.startDate.localeCompare(a.startDate)
        );
        this.loading = false;
      },
      error: (e) => {
        this.error = e?.error?.message || 'Greška pri učitavanju.';
        this.loading = false;
      }
    });
  }

  isFuture(v: VacationPeriod): boolean {
    return v.startDate > this.today;
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { startDate, endDate, note } = this.form.value;
    if (endDate < startDate) {
      this.error = 'Datum završetka ne može biti pre datuma početka.';
      return;
    }
    this.saving = true;
    this.error = null;
    this.service.addVacation(this.employee.id, { startDate, endDate, note }, this.adminPin).subscribe({
      next: () => {
        this.saving = false;
        this.showForm = false;
        this.form.reset();
        this.load();
      },
      error: (e) => {
        this.error = e?.error?.message || 'Greška pri čuvanju.';
        this.saving = false;
      }
    });
  }

  remove(v: VacationPeriod): void {
    if (!confirm('Obrisati godišnji odmor?')) return;
    this.service.deleteVacation(v.id, this.adminPin).subscribe({
      next: () => this.load(),
      error: (e) => {
        this.error = e?.error?.message || 'Greška pri brisanju.';
      }
    });
  }

  onBackdrop(): void {
    this.close.emit();
  }

  stop(e: MouseEvent): void {
    e.stopPropagation();
  }

  fmt(d: string): string {
    if (!d) return '—';
    const [y, m, day] = d.split('-');
    return `${day}.${m}.${y}`;
  }
}
