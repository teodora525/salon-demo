import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators, FormControl } from '@angular/forms';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { DayOfWeek, SalonHoursDto, SalonHoursUpsertDto } from '../../../models/salon-hours.model';

type DayRow = {
  day: DayOfWeek;
  label: string;
  form: FormGroup;
};

@Component({
  selector: 'app-salon-working-time',
  templateUrl: './salon-working-time.html',
  styleUrls: ['./salon-working-time.css'],
  standalone: false
})
export class SalonWorkingTimeComponent implements OnInit {
  loading = false;
  saving = false;
  error: string | null = null;
  success: string | null = null;

  days: DayRow[] = [];
  timeOptions: string[] = [];

  // redosled dana (pon->ned) da UI bude logičan
  private order: DayOfWeek[] = ['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY'];
  private labels: Record<DayOfWeek, string> = {
    MONDAY: 'Ponedeljak',
    TUESDAY: 'Utorak',
    WEDNESDAY: 'Sreda',
    THURSDAY: 'Četvrtak',
    FRIDAY: 'Petak',
    SATURDAY: 'Subota',
    SUNDAY: 'Nedelja'
  };

  constructor(
    private fb: FormBuilder,
    private salonHoursApi: SalonHoursApiService
  ) {}

  ngOnInit(): void {
    // Generišemo vremena na 15 min
    for (let h = 0; h < 24; h++) {
      for (let m = 0; m < 60; m += 15) {
        const hh = h.toString().padStart(2, '0');
        const mm = m.toString().padStart(2, '0');
        this.timeOptions.push(`${hh}:${mm}`);
      }
    }

    this.days = this.order.map(day => {
      const form = this.fb.group({
        open: [true],
        firstShiftStart: ['08:00', Validators.required],
        firstShiftEnd:   ['14:00', Validators.required],
        secondShiftStart: ['14:00', Validators.required],
        secondShiftEnd:   ['20:00', Validators.required],
        note: ['']
      });

      form.get('open')?.valueChanges.subscribe(open => {
        const controls = ['firstShiftStart', 'firstShiftEnd', 'secondShiftStart', 'secondShiftEnd'];
        controls.forEach(c => {
          const ctrl = form.get(c);
          if (open) ctrl?.enable({ emitEvent: false });
          else ctrl?.disable({ emitEvent: false });
        });
      });

      return {
        day,
        label: this.labels[day],
        form
      };
    });

    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = null;
    this.success = null;

    this.salonHoursApi.getWeekly().subscribe({
      next: (weekly) => {
        // weekly je objekat { MONDAY: {...}, ... }
        this.days.forEach(r => {
          const dto = (weekly as any)[r.day] as SalonHoursDto | undefined;
          if (!dto) return;

          r.form.patchValue({
            open: dto.open,
            firstShiftStart: dto.firstShiftStart ?? '08:00',
            firstShiftEnd: dto.firstShiftEnd ?? '14:00',
            secondShiftStart: dto.secondShiftStart ?? '14:00',
            secondShiftEnd: dto.secondShiftEnd ?? '20:00',
            note: (dto as any).note ?? ''
          });
        });

        this.loading = false;
      },
      error: () => {
        this.error = 'Ne mogu da učitam radno vreme.';
        this.loading = false;
      }
    });
  }

  // opcionalno: kopiraj vremena iz jednog dana na sve ostale
  applyToAll(fromDay: DayOfWeek): void {
    const src = this.days.find(d => d.day === fromDay);
    if (!src) return;

    const v = src.form.getRawValue();
    this.days.forEach(d => {
      d.form.patchValue({
        open: v.open,
        firstShiftStart: v.firstShiftStart,
        firstShiftEnd: v.firstShiftEnd,
        secondShiftStart: v.secondShiftStart,
        secondShiftEnd: v.secondShiftEnd
      });
    });
  }

  save(): void {
    this.error = null;
    this.success = null;

    // validacija po danima
    for (const r of this.days) {
      const v = r.form.getRawValue();

      if (!v.open) continue; // zatvoreno: vremena ne bitna

      if (!v.firstShiftStart || !v.firstShiftEnd || !v.secondShiftStart || !v.secondShiftEnd) {
        this.error = `Popuni sva vremena za: ${r.label}`;
        return;
      }

      if (v.firstShiftStart >= v.firstShiftEnd) {
        this.error = `${r.label}: Prva smena - početak mora biti pre kraja.`;
        return;
      }
      if (v.secondShiftStart >= v.secondShiftEnd) {
        this.error = `${r.label}: Druga smena - početak mora biti pre kraja.`;
        return;
      }
      if (v.firstShiftEnd > v.secondShiftStart) {
        this.error = `${r.label}: Smena 1 i Smena 2 se preklapaju.`;
        return;
      }
    }

    this.saving = true;

    // snimamo svaki dan posebno (PUT /weekly/{day})
    const reqs = this.days.map(r => {
      const v = r.form.getRawValue();

      const dto: SalonHoursUpsertDto = {
        open: !!v.open,
        firstShiftStart: v.open ? v.firstShiftStart : null,
        firstShiftEnd: v.open ? v.firstShiftEnd : null,
        secondShiftStart: v.open ? v.secondShiftStart : null,
        secondShiftEnd: v.open ? v.secondShiftEnd : null,
        note: v.note ?? null
      };

      return this.salonHoursApi.updateWeekly(r.day, dto);
    });

    import('rxjs').then(rx => {
      rx.forkJoin(reqs).subscribe({
        next: () => {
          this.success = 'Sačuvano.';
          this.saving = false;
        },
        error: () => {
          this.error = 'Greška pri čuvanju.';
          this.saving = false;
        }
      });
    });
  }
}
