import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators, FormGroup } from '@angular/forms';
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

  form!: FormGroup;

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
      next: (dto: SalonSettingsDto) => {
        this.form.patchValue(dto);
        this.loading = false;
      },
      error: () => {
        this.error = 'Ne mogu da učitam podešavanja.';
        this.loading = false;
      }
    });
  }

  save(): void {
    this.error = null;
    this.success = null;

    if (this.form.invalid) {
      this.error = 'Popuni sva polja.';
      return;
    }

    const v = this.form.value as SalonSettingsDto;

    if (v.firstShiftStart >= v.firstShiftEnd) {
      this.error = 'Prva smena: početak mora biti pre kraja.';
      return;
    }

    if (v.secondShiftStart >= v.secondShiftEnd) {
      this.error = 'Druga smena: početak mora biti pre kraja.';
      return;
    }

    if (v.firstShiftEnd > v.secondShiftStart) {
      this.error = 'Smena 1 i Smena 2 se preklapaju.';
      return;
    }

    this.saving = true;
    this.salonSettings.update(v).subscribe({
      next: (saved) => {
        this.form.patchValue(saved);
        this.success = 'Sačuvano.';
        this.saving = false;
      },
      error: () => {
        this.error = 'Greška pri čuvanju.';
        this.saving = false;
      }
    });
  }
}
