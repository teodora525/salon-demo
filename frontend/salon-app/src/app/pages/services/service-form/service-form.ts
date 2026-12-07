import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ServicesApiService } from '../../../services/service.service';
import { SalonService } from '../../../models/service.model';

@Component({
  selector: 'app-service-form',
  templateUrl: './service-form.html',
  styleUrls: ['./service-form.css'],
  standalone: false
})
export class ServiceForm implements OnInit {
  id?: string;
  form: FormGroup;
  tab: 'form' | 'history' = 'form';
  deactivatedServices: SalonService[] = [];
  loadingHistory = false;
  saving = false;
  errorMessage = '';
  serviceToHardDelete?: SalonService;

  constructor(
    private fb: FormBuilder,
    private service: ServicesApiService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.form = this.fb.group({
      code: ['', [Validators.required, Validators.minLength(1), Validators.maxLength(30)]],
      name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
      baseDurationMinutes: [30, [Validators.required, Validators.min(1), Validators.max(600)]],
      price: [0, [Validators.required, Validators.min(0)]],
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.id = idParam;

      this.service.getById(this.id).subscribe({
        next: (srv) => this.form.patchValue(srv),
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
    this.loadingHistory = true;
    this.service.getDeactivated().subscribe({
      next: (data) => {
        this.deactivatedServices = data;
        this.loadingHistory = false;
      },
      error: () => {
        this.loadingHistory = false;
      }
    });
  }

  reactivate(s: SalonService): void {
    if (!s.id) return;
    this.service.reactivate(s.id).subscribe({
      next: () => {
        this.router.navigate(['/services']);
      },
      error: (err) => console.error(err),
    });
  }

  confirmHardDelete(s: SalonService): void {
    this.serviceToHardDelete = s;
  }

  cancelHardDelete(): void {
    this.serviceToHardDelete = undefined;
  }

  hardDelete(): void {
    const i = this.serviceToHardDelete?.id;
    if (!i) return;
    
    this.service.hardDelete(i).subscribe({
      next: () => {
        this.deactivatedServices = this.deactivatedServices.filter(x => x.id !== i);
        this.serviceToHardDelete = undefined;
      },
      error: (err) => {
        alert('Prvo obrišite sve račune i proizvode vezane za ovu uslugu ukoliko ih ima, inače nećete moći da je trajno obrišete.');
        console.error(err);
        this.serviceToHardDelete = undefined;
      }
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload: SalonService = {
      ...this.form.value,
      baseDurationMinutes: Number(this.form.value.baseDurationMinutes),
      price: Number(this.form.value.price),
    };

    this.saving = true;
    this.errorMessage = '';

    const req = this.id
      ? this.service.update(this.id, payload)
      : this.service.create(payload);

    req.subscribe({
      next: () => {
        this.saving = false;
        this.router.navigate(['/services']);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err?.error?.message || 'Greška pri čuvanju usluge (proverite da li šifra već postoji).';
      },
    });
  }

  cancel(): void {
    this.router.navigate(['/services']);
  }

  get f() {
    return this.form.controls;
  }
}
