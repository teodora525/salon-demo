import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { AuthService } from '../../../services/auth.service';
import { UserDto, UserRole } from '../../../models/auth.model';

@Component({
  selector: 'app-salon-profile',
  templateUrl: './salon-profile.html',
  styleUrls: ['./salon-profile.css'],
  standalone: false
})
export class SalonProfileComponent implements OnInit {
  profileForm: FormGroup;
  userForm: FormGroup;
  passwordForm: FormGroup;

  users: UserDto[] = [];
  loadingUsers = false;

  savingProfile = false;
  profileMsg = '';
  profileErr = '';

  savingUser = false;
  userMsg = '';
  userErr = '';

  savingPassword = false;
  passwordMsg = '';
  passwordErr = '';

  currencies = ['RSD', 'EUR', 'BAM', 'MKD', 'USD'];
  timezones = [
    'Europe/Belgrade',
    'Europe/Sarajevo',
    'Europe/Zagreb',
    'Europe/Podgorica',
    'Europe/Skopje',
    'Europe/Vienna',
    'Europe/Berlin',
    'Europe/London',
    'UTC'
  ];

  constructor(private fb: FormBuilder, public auth: AuthService) {
    this.profileForm = this.fb.group({
      name: ['', [Validators.required, Validators.minLength(2)]],
      phone: [''],
      address: [''],
      logoUrl: [''],
      currency: ['RSD', Validators.required],
      timezone: ['Europe/Belgrade', Validators.required]
    });

    this.userForm = this.fb.group({
      firstName: ['', [Validators.required, Validators.minLength(2)]],
      lastName: ['', [Validators.required, Validators.minLength(2)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
      role: ['STAFF' as UserRole, Validators.required]
    });

    this.passwordForm = this.fb.group({
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  ngOnInit(): void {
    const salon = this.auth.currentSalon;
    if (salon) {
      this.profileForm.patchValue({
        name: salon.name,
        phone: salon.phone || '',
        address: salon.address || '',
        logoUrl: salon.logoUrl || '',
        currency: salon.currency || 'RSD',
        timezone: salon.timezone || 'Europe/Belgrade'
      });
    }
    this.loadUsers();
  }

  loadUsers(): void {
    this.loadingUsers = true;
    this.auth.getSalonUsers().subscribe({
      next: (list) => {
        this.users = list ?? [];
        this.loadingUsers = false;
      },
      error: () => {
        this.loadingUsers = false;
      }
    });
  }

  saveProfile(): void {
    if (this.profileForm.invalid) {
      this.profileForm.markAllAsTouched();
      return;
    }
    this.savingProfile = true;
    this.profileMsg = '';
    this.profileErr = '';

    this.auth.updateSalonProfile(this.profileForm.value).subscribe({
      next: () => {
        this.savingProfile = false;
        this.profileMsg = 'Podešavanja salona su sačuvana.';
      },
      error: (err) => {
        this.savingProfile = false;
        this.profileErr = err?.error?.message || 'Greška pri čuvanju podešavanja salona.';
      }
    });
  }

  createUser(): void {
    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      return;
    }
    this.savingUser = true;
    this.userMsg = '';
    this.userErr = '';

    this.auth.createSalonUser(this.userForm.value).subscribe({
      next: () => {
        this.savingUser = false;
        this.userMsg = 'Korisnički nalog je uspešno kreiran.';
        this.userForm.reset({ role: 'STAFF' });
        this.loadUsers();
      },
      error: (err) => {
        this.savingUser = false;
        this.userErr = err?.error?.message || 'Greška pri kreiranju korisnika.';
      }
    });
  }

  toggleActive(u: UserDto): void {
    this.auth.toggleSalonUserActive(u.id).subscribe({
      next: () => this.loadUsers(),
      error: (err) => alert(err?.error?.message || 'Greška pri izmeni statusa korisnika.')
    });
  }

  changePassword(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }
    this.savingPassword = true;
    this.passwordMsg = '';
    this.passwordErr = '';

    const { currentPassword, newPassword } = this.passwordForm.value;
    this.auth.changePassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.savingPassword = false;
        this.passwordMsg = 'Lozinka je uspešno promenjena.';
        this.passwordForm.reset();
      },
      error: (err) => {
        this.savingPassword = false;
        this.passwordErr = err?.error?.message || 'Greška pri promeni lozinke.';
      }
    });
  }

  roleName(role: UserRole): string {
    switch (role) {
      case 'SALON_OWNER': return 'Vlasnik';
      case 'MANAGER': return 'Menadžer';
      case 'STAFF': return 'Osoblje';
      case 'SUPER_ADMIN': return 'Super Admin';
      default: return role;
    }
  }
}
