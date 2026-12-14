import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { SalonStatus, SalonSummaryDto } from '../../models/auth.model';

@Component({
  selector: 'app-super-admin',
  templateUrl: './super-admin.html',
  styleUrls: ['./super-admin.css'],
  standalone: false
})
export class SuperAdminComponent implements OnInit {
  salons: SalonSummaryDto[] = [];
  loading = false;

  showCreateForm = false;
  saving = false;
  successMsg = '';
  errorMsg = '';

  form: FormGroup;
  currencies = ['RSD', 'EUR', 'BAM', 'MKD', 'USD'];

  constructor(private fb: FormBuilder, private auth: AuthService) {
    this.form = this.fb.group({
      salonName: ['', [Validators.required, Validators.minLength(2)]],
      salonPhone: [''],
      salonAddress: [''],
      currency: ['RSD', Validators.required],
      firstName: ['', [Validators.required, Validators.minLength(2)]],
      lastName: ['', [Validators.required, Validators.minLength(2)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  ngOnInit(): void {
    this.loadSalons();
  }

  loadSalons(): void {
    this.loading = true;
    this.auth.listAllSalons().subscribe({
      next: (data) => {
        this.salons = data ?? [];
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.errorMsg = err?.error?.message || 'Greška pri učitavanju salona.';
      }
    });
  }

  toggleForm(): void {
    this.showCreateForm = !this.showCreateForm;
    this.errorMsg = '';
    this.successMsg = '';
  }

  createSalon(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving = true;
    this.errorMsg = '';
    this.successMsg = '';

    this.auth.createSalon(this.form.value).subscribe({
      next: (created) => {
        this.saving = false;
        this.successMsg = `Salon "${created.name}" (${created.ownerEmail}) je uspešno kreiran!`;
        this.form.reset({ currency: 'RSD' });
        this.showCreateForm = false;
        this.loadSalons();
      },
      error: (err) => {
        this.saving = false;
        this.errorMsg = err?.error?.message || 'Greška pri kreiranju salona.';
      }
    });
  }

  changeStatus(salon: SalonSummaryDto, status: SalonStatus): void {
    this.auth.updateSalonStatus(salon.id, status).subscribe({
      next: () => this.loadSalons(),
      error: (err) => alert(err?.error?.message || 'Greška pri promeni statusa salona.')
    });
  }
}
