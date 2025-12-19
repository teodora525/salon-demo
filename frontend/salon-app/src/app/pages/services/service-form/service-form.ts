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
  id?: number;
  form: FormGroup;

  constructor(
    private fb: FormBuilder,
    private service: ServicesApiService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.form = this.fb.group({
      code: ['', [Validators.required, Validators.minLength(1), Validators.maxLength(30)]],
      name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
      duration: [30, [Validators.required, Validators.min(1), Validators.max(600)]],
      price: [0, [Validators.required, Validators.min(0)]],
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.id = Number(idParam);

      this.service.getById(this.id).subscribe({
        next: (srv) => this.form.patchValue(srv),
        error: (err) => console.error(err),
      });
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload: SalonService = {
      ...this.form.value,
      duration: Number(this.form.value.duration),
      price: Number(this.form.value.price),
    };

    const req = this.id
      ? this.service.update(this.id, payload)
      : this.service.create(payload);

    req.subscribe({
      next: () => this.router.navigate(['/services']),
      error: (err) => console.error(err),
    });
  }

  cancel(): void {
    this.router.navigate(['/services']);
  }

  get f() {
    return this.form.controls;
  }
}
