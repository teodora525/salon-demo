import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { EmployeeService } from '../../../services/employee.service';
import { Employee, EmployeeRole } from '../../../models/employee.model';

@Component({
  selector: 'app-employee-form',
  templateUrl: './employee-form.html',
  styleUrls: ['./employee-form.css'],
  standalone: false
})
export class EmployeeForm implements OnInit {
  id?: number;
  roles: EmployeeRole[] = [];
  form: FormGroup;

  constructor(
    private fb: FormBuilder,
    private service: EmployeeService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.form = this.fb.group({
      name: ['', [Validators.required, Validators.minLength(2)]],
      lastName: ['', [Validators.required, Validators.minLength(2)]],
      phoneNumber: ['', [Validators.required, Validators.minLength(6)]],
      role: [EmployeeRole.FRIZER, Validators.required],
      slava: [''],
      vacation: [''],
    });
  }

  ngOnInit(): void {
    this.roles = this.service.getRoles();

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.id = Number(idParam);

      this.service.getById(this.id).subscribe({
        next: (emp) => this.form.patchValue(emp),
        error: (err) => console.error(err),
      });
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload = this.form.value as Employee;

    const req = this.id
      ? this.service.update(this.id, payload)
      : this.service.create(payload);

    req.subscribe({
      next: () => this.router.navigate(['/employees']),
      error: (err) => console.error(err),
    });
  }

  cancel(): void {
    this.router.navigate(['/employees']);
  }

  get f() {
    return this.form.controls;
  }
}
