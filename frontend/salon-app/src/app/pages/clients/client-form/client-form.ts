import { Component, OnInit } from '@angular/core';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Gender } from '../../../models/client.model';
import {ClientsService} from '../../../services/client.service';

@Component({
  selector: 'app-client-form',
  templateUrl: './client-form.html',
  styleUrls: ['./client-form.css'],
  standalone: false

})
export class ClientFormComponent implements OnInit {

  id?: number;
  form!: FormGroup;
  genders: Gender[] = ['MUSKI', 'ZENSKI'];

  constructor(
    private fb: FormBuilder,
    private service: ClientsService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    // ✅ form se inicijalizuje ovde → nema "fb used before init"
    this.form = this.fb.group({
      name: ['', Validators.required],
      lastName: ['', Validators.required],
      gender: ['MUSKI', Validators.required],
      phoneNumber: ['', Validators.required],
      birthDate: [''],
      note: ['']
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.id = +idParam;
      this.service.getById(this.id).subscribe({
        next: (c) => this.form.patchValue(c as any),
        error: () => {
          alert('Ne mogu da učitam klijenta');
          this.router.navigate(['/clients']);
        }
      });
    }
  }

  save() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload = this.form.value;

    if (this.id) {
      this.service.update(this.id, payload as any)
        .subscribe(() => this.router.navigate(['/clients']));
    } else {
      this.service.create(payload as any)
        .subscribe(() => this.router.navigate(['/clients']));
    }
  }

  cancel() {
    this.router.navigate(['/clients']);
  }
}
