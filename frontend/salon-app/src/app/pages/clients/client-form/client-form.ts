import {Component, OnInit, OnDestroy} from '@angular/core';
import {Subscription} from 'rxjs';
import {AbstractControl, FormBuilder, FormGroup, ValidatorFn, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {Gender} from '../../../models/client.model';
import {ClientsService} from '../../../services/client.service';
import {genderLabel} from '../../../shared/label-maps';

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
  selector: 'app-client-form',
  templateUrl: './client-form.html',
  styleUrls: ['./client-form.css'],
  standalone: false
})
export class ClientFormComponent implements OnInit, OnDestroy {
  private dobSub?: Subscription;

  id?: string;
  clientFullName = '';
  form!: FormGroup;
  saving = false;
  errorMessage = '';
  genders: Gender[] = [Gender.MALE, Gender.FEMALE];
  genderLabel = genderLabel;

  // Date of birth dropdowns
  get dobDays(): number[] {
    const month: number | null = this.form?.get('dobMonth')?.value ?? null;
    const year: number | null = this.form?.get('dobYear')?.value ?? null;
    if (!month) return Array.from({length: 31}, (_, i) => i + 1);
    // day 0 of next month = last day of this month; use leap year 2000 when year not set
    const maxDay = new Date(year ?? 2000, month, 0).getDate();
    return Array.from({length: maxDay}, (_, i) => i + 1);
  }
  dobMonths = [
    {value: 1, label: 'Januar'}, {value: 2, label: 'Februar'}, {value: 3, label: 'Mart'},
    {value: 4, label: 'April'}, {value: 5, label: 'Maj'}, {value: 6, label: 'Jun'},
    {value: 7, label: 'Jul'}, {value: 8, label: 'Avgust'}, {value: 9, label: 'Septembar'},
    {value: 10, label: 'Oktobar'}, {value: 11, label: 'Novembar'}, {value: 12, label: 'Decembar'}
  ];
  dobYears: number[] = [];

  constructor(
    private fb: FormBuilder,
    private service: ClientsService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    const currentYear = new Date().getFullYear();
    for (let y = currentYear; y >= currentYear - 100; y--) {
      this.dobYears.push(y);
    }

    this.form = this.fb.group({
      firstName: ['', [Validators.required, Validators.minLength(2)]],
      lastName: ['', [Validators.required, Validators.minLength(2)]],
      gender: ['MALE', Validators.required],
      phoneNumber: ['', [Validators.required, phoneValidator()]],
      dobYear: [null],
      dobMonth: [null],
      dobDay: [null],
      hairdresserNotes: ['']
    });
  }

  ngOnInit(): void {
    const clampDay = () => {
      const day: number | null = this.form.get('dobDay')?.value ?? null;
      if (day != null && day > this.dobDays.length) {
        this.form.get('dobDay')!.setValue(null);
      }
    };
    this.dobSub = this.form.get('dobMonth')!.valueChanges.subscribe(clampDay);
    this.dobSub.add(this.form.get('dobYear')!.valueChanges.subscribe(clampDay));

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.id = idParam;
      this.service.getById(this.id).subscribe({
        next: (c) => {
          this.form.patchValue(c as any);
          this.clientFullName = `${c.firstName} ${c.lastName}`;
          if (c.dateOfBirth) {
            const parts = c.dateOfBirth.split('-');
            this.form.patchValue({
              dobYear: +parts[0],
              dobMonth: +parts[1],
              dobDay: +parts[2]
            });
          }
        },
        error: () => {
          this.router.navigate(['/clients']);
        }
      });
    }
  }

  ngOnDestroy(): void {
    this.dobSub?.unsubscribe();
  }

  onPhoneInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    input.value = input.value.replace(/[^0-9+]/g, '');
    this.form.get('phoneNumber')!.setValue(input.value, {emitEvent: false});
  }

  save() {
    const fn = this.form.get('firstName')!;
    const ln = this.form.get('lastName')!;
    fn.setValue(capitalize((fn.value || '').trim()));
    ln.setValue(capitalize((ln.value || '').trim()));

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const v = this.form.value;
    let dateOfBirth: string | null = null;
    if (v.dobYear && v.dobMonth && v.dobDay) {
      const mm = String(v.dobMonth).padStart(2, '0');
      const dd = String(v.dobDay).padStart(2, '0');
      dateOfBirth = `${v.dobYear}-${mm}-${dd}`;
    }

    const payload = {
      firstName: v.firstName,
      lastName: v.lastName,
      gender: v.gender,
      phoneNumber: v.phoneNumber,
      dateOfBirth,
      hairdresserNotes: v.hairdresserNotes
    };

    this.saving = true;
    this.errorMessage = '';

    const req = this.id
      ? this.service.update(this.id, payload as any)
      : this.service.create(payload as any);

    req.subscribe({
      next: () => {
        this.saving = false;
        this.router.navigate(['/clients']);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err?.error?.message || 'Greška pri čuvanju klijenta. Pokušajte ponovo.';
      }
    });
  }

  cancel() {
    this.router.navigate(['/clients']);
  }

  get f() {
    return this.form.controls;
  }
}
