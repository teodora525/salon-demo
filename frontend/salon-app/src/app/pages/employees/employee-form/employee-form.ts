import { Component, OnInit } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, ValidatorFn, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { EmployeeService } from '../../../services/employee.service';
import { Employee, EmployeeRole } from '../../../models/employee.model';
import { roleLabel } from '../../../shared/label-maps';

function phoneValidator(): ValidatorFn {
  return (control: AbstractControl) => {
    const v = (control.value || '').trim();
    if (!v) return null;
    return /^\+?[0-9]{6,15}$/.test(v) ? null : {phoneFormat: true};
  };
}

function capitalize(value: string): string {
  if (!value) return value;
  return value.replace(/(^|[\s-])(\S)/g, (_, sep, ch) => sep + ch.toUpperCase());
}

@Component({
  selector: 'app-employee-form',
  templateUrl: './employee-form.html',
  styleUrls: ['./employee-form.css'],
  standalone: false
})
export class EmployeeForm implements OnInit {
  id?: string;
  roles: EmployeeRole[] = [];
  roleLabel = roleLabel;
  form: FormGroup;

  tab: 'form' | 'history' = 'form';
  deactivatedEmployees: Employee[] = [];
  loadingHistory = false;
  saving = false;
  errorMessage = '';

  // Slava month/day options
  months = [
    { value: 1, label: 'Januar' }, { value: 2, label: 'Februar' }, { value: 3, label: 'Mart' },
    { value: 4, label: 'April' }, { value: 5, label: 'Maj' }, { value: 6, label: 'Jun' },
    { value: 7, label: 'Jul' }, { value: 8, label: 'Avgust' }, { value: 9, label: 'Septembar' },
    { value: 10, label: 'Oktobar' }, { value: 11, label: 'Novembar' }, { value: 12, label: 'Decembar' }
  ];
  days: number[] = Array.from({ length: 31 }, (_, i) => i + 1);

  constructor(
    private fb: FormBuilder,
    private service: EmployeeService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.form = this.fb.group({
      firstName: ['', [Validators.required, Validators.minLength(2)]],
      lastName: ['', [Validators.required, Validators.minLength(2)]],
      phoneNumber: ['', [Validators.required, phoneValidator()]],
      role: [EmployeeRole.HAIRDRESSER, Validators.required],
      patronSaintName: [''],
      patronSaintMonth: [null],
      patronSaintDayOfMonth: [null],
    });
  }

  ngOnInit(): void {
    this.roles = this.service.getRoles();

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam && idParam !== 'NaN' && idParam !== 'undefined') {
      this.id = idParam;

      this.service.getById(this.id).subscribe({
        next: (emp) => {
          this.form.patchValue(emp);
          if (emp.patronSaintDay) {
            const parsed = this.parsePatronSaintDay(emp.patronSaintDay);
            this.form.patchValue({
              patronSaintName: parsed.name,
              patronSaintMonth: parsed.month,
              patronSaintDayOfMonth: parsed.day,
            });
          }
        },
        error: (err) => console.error(err),
      });
    } else {
      this.loadDeactivated();
    }
  }

  setTab(t: 'form' | 'history'): void {
    this.tab = t;
    if (t === 'history' && !this.loadingHistory) {
      this.loadDeactivated();
    }
  }

  loadDeactivated(): void {
    const pin = this.service.adminPin;
    if (!pin) {
      this.errorMessage = 'Admin sesija je istekla. Vratite se na listu zaposlenih i ponovo unesite PIN.';
      return;
    }
    this.loadingHistory = true;
    this.errorMessage = '';
    this.service.getDeactivated(pin).subscribe({
      next: (data) => {
        this.deactivatedEmployees = data;
        this.loadingHistory = false;
      },
      error: (err) => {
        this.loadingHistory = false;
        this.errorMessage = err?.status === 401
          ? 'Admin PIN nije važeći. Vratite se na listu zaposlenih i unesite PIN ponovo.'
          : (err?.error?.message || 'Greška pri učitavanju deaktiviranih zaposlenih.');
      }
    });
  }

  reactivate(e: Employee): void {
    if (!e.id) return;
    const pin = this.service.adminPin;
    if (!pin) {
      this.errorMessage = 'Admin sesija je istekla. Vratite se na listu zaposlenih i ponovo unesite PIN.';
      return;
    }
    this.errorMessage = '';
    this.service.reactivate(e.id, pin).subscribe({
      next: () => this.router.navigate(['/employees']),
      error: (err) => {
        this.errorMessage = err?.status === 401
          ? 'Admin PIN nije važeći. Vratite se na listu zaposlenih i unesite PIN ponovo.'
          : (err?.error?.message || 'Greška pri aktiviranju zaposlenog.');
      },
    });
  }

  private parsePatronSaintDay(value: string): { name: string; month: number | null; day: number | null } {
    const matchWithName = value.match(/^(.+?)\s*\((\d{1,2})\.(\d{1,2})\.?\)$/);
    if (matchWithName) {
      return { name: matchWithName[1].trim(), day: +matchWithName[2], month: +matchWithName[3] };
    }
    const matchDateOnly = value.match(/^(\d{1,2})\.(\d{1,2})\.?$/);
    if (matchDateOnly) {
      return { name: '', day: +matchDateOnly[1], month: +matchDateOnly[2] };
    }
    return { name: value, month: null, day: null };
  }

  private buildPatronSaintDay(): string {
    const name = (this.form.value.patronSaintName || '').trim();
    const month = this.form.value.patronSaintMonth;
    const day = this.form.value.patronSaintDayOfMonth;

    if (name && day && month) {
      return `${name} (${day}.${month}.)`;
    }
    if (day && month) {
      return `${day}.${month}.`;
    }
    return name;
  }

  onPhoneInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    input.value = input.value.replace(/[^0-9+]/g, '');
    this.form.get('phoneNumber')!.setValue(input.value, {emitEvent: false});
  }

  save(): void {
    const fn = this.form.get('firstName')!;
    const ln = this.form.get('lastName')!;
    fn.setValue(capitalize((fn.value || '').trim()));
    ln.setValue(capitalize((ln.value || '').trim()));

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const pin = this.service.adminPin;
    if (!pin) {
      this.errorMessage = 'Admin sesija je istekla (stranica je osvežena). Vratite se na listu zaposlenih i ponovo unesite PIN.';
      return;
    }

    const formVal = this.form.value;
    const payload: any = {
      firstName: formVal.firstName,
      lastName: formVal.lastName,
      phoneNumber: formVal.phoneNumber,
      role: formVal.role,
      patronSaintDay: this.buildPatronSaintDay() || null,
    };

    this.saving = true;
    this.errorMessage = '';

    const req = this.id
      ? this.service.update(this.id, payload, pin)
      : this.service.create(payload, pin);

    req.subscribe({
      next: () => {
        this.saving = false;
        this.router.navigate(['/employees']);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err?.status === 401
          ? 'Admin PIN nije važeći. Vratite se na listu zaposlenih i unesite PIN ponovo.'
          : (err?.error?.message || 'Greška pri čuvanju zaposlenog.');
      },
    });
  }

  cancel(): void {
    this.router.navigate(['/employees']);
  }

  get f() {
    return this.form.controls;
  }
}
