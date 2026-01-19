import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { SalonSettingsService } from '../../../services/salon-settings.service';
import { SalonSettingsDto } from '../../../models/salon-settings.model';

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

  form!: ReturnType<FormBuilder['group']>;

  constructor(
    private fb: FormBuilder,
    private salonSettings: SalonSettingsService
  ) {}

  ngOnInit(): void {
    this.form = this.fb.group({
      worksSunday: [false],

      firstShiftStart: ['08:00', Validators.required],
      firstShiftEnd:   ['14:00', Validators.required],

      secondShiftStart: ['14:00', Validators.required],
      secondShiftEnd:   ['20:00', Validators.required],
    });

    this.load();
  }


  load(): void {
    this.loading = true;
    this.error = null;
    this.success = null;

    this.salonSettings.get().subscribe({
      next: (dto) => {
        this.form.patchValue(dto);
        this.loading = false;
      },
      error: () => {
        this.error = 'Ne mogu da učitam podešavanja radnog vremena.';
        this.loading = false;
      }
    });
  }

  save(): void {
    this.success = null;
    this.error = null;

    if (this.form.invalid) {
      this.error = 'Popuni sva polja za smene.';
      this.form.markAllAsTouched();
      return;
    }

    const v = this.form.value as SalonSettingsDto;

    // Minimalna validacija vremena (da ne snimi gluposti)
    if (!this.isTimeOrderValid(v.firstShiftStart, v.firstShiftEnd)) {
      this.error = 'Prva smena: početak mora biti pre kraja.';
      return;
    }
    if (!this.isTimeOrderValid(v.secondShiftStart, v.secondShiftEnd)) {
      this.error = 'Druga smena: početak mora biti pre kraja.';
      return;
    }
    // preporuka: da se smene ne preklapaju (možeš ukloniti ako želiš)
    if (v.firstShiftEnd > v.secondShiftStart) {
      this.error = 'Smena 1 i Smena 2 se preklapaju. Proveri vremena.';
      return;
    }

    this.saving = true;
    this.salonSettings.update(v).subscribe({
      next: (updated) => {
        this.form.patchValue(updated);
        this.success = 'Sačuvano.';
        this.saving = false;
      },
      error: () => {
        this.error = 'Greška pri čuvanju.';
        this.saving = false;
      }
    });
  }

  private isTimeOrderValid(start: string, end: string): boolean {
    return start < end; // radi jer je format "HH:mm"
  }
}
