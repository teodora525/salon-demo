import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {Gender} from '../../../models/client.model';
import {ClientsService} from '../../../services/client.service';

@Component({
  selector: 'app-client-form',
  templateUrl: './client-form.html',
  standalone: false

})
export class ClientFormComponent implements OnInit {

  id?: string;
  clientFullName = '';
  form!: FormGroup;
  genders: Gender[] = [Gender.MUSKI, Gender.ZENSKI];

  constructor(
    private fb: FormBuilder,
    private service: ClientsService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.form = this.fb.group({
      firstName: ['', Validators.required],
      lastName: ['', Validators.required],
      gender: ['MUSKI', Validators.required],
      phoneNumber: ['', Validators.required],
      dateOfBirth: [''],
      hairdresserNotes: ['']
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.id = idParam;
      this.service.getById(this.id).subscribe({
        next: (c) => {
          this.form.patchValue(c as any);
          this.clientFullName = `${c.firstName} ${c.lastName}`;
        },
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
