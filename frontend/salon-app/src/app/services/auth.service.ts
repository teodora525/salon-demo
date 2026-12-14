import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Title } from '@angular/platform-browser';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import {
  AuthResponse,
  CreateSalonRequest,
  CreateSalonUserRequest,
  LoginRequest,
  SalonDto,
  SalonProfileUpdateRequest,
  SalonStatus,
  SalonSummaryDto,
  UserDto,
  UserRole
} from '../models/auth.model';

const ACCESS_TOKEN_KEY = 'salon_access_token';
const REFRESH_TOKEN_KEY = 'salon_refresh_token';
const USER_KEY = 'salon_user';
const SALON_KEY = 'salon_profile';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private userSubject = new BehaviorSubject<UserDto | null>(this.readStored<UserDto>(USER_KEY));
  private salonSubject = new BehaviorSubject<SalonDto | null>(this.readStored<SalonDto>(SALON_KEY));

  user$ = this.userSubject.asObservable();
  salon$ = this.salonSubject.asObservable();

  constructor(
    private http: HttpClient,
    private router: Router,
    private titleService: Title
  ) {
    this.syncDocumentTitle(this.salonSubject.value);
  }

  get accessToken(): string | null {
    return localStorage.getItem(ACCESS_TOKEN_KEY);
  }

  get refreshToken(): string | null {
    return localStorage.getItem(REFRESH_TOKEN_KEY);
  }

  get currentUser(): UserDto | null {
    return this.userSubject.value;
  }

  get currentSalon(): SalonDto | null {
    return this.salonSubject.value;
  }

  get salonName(): string {
    if (this.isSuperAdmin() && !this.salonSubject.value) {
      return 'Super Admin Panel';
    }
    return this.salonSubject.value?.name || 'Salon';
  }

  get currency(): string {
    return this.salonSubject.value?.currency || 'RSD';
  }

  isLoggedIn(): boolean {
    return !!this.accessToken && !!this.userSubject.value;
  }

  hasRole(...roles: UserRole[]): boolean {
    const role = this.userSubject.value?.role;
    return !!role && roles.includes(role);
  }

  isSuperAdmin(): boolean {
    return this.hasRole('SUPER_ADMIN');
  }

  isManagerOrOwner(): boolean {
    return this.hasRole('SALON_OWNER', 'MANAGER', 'SUPER_ADMIN');
  }

  login(req: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login', req).pipe(
      tap(res => this.persistSession(res))
    );
  }

  refresh(): Observable<AuthResponse> {
    const refreshToken = this.refreshToken;
    return this.http.post<AuthResponse>('/api/auth/refresh', { refreshToken }).pipe(
      tap(res => this.persistSession(res))
    );
  }

  loadMe(): Observable<AuthResponse> {
    return this.http.get<AuthResponse>('/api/auth/me').pipe(
      tap(res => {
        if (res.user) {
          localStorage.setItem(USER_KEY, JSON.stringify(res.user));
          this.userSubject.next(res.user);
        }
        if (res.salon) {
          localStorage.setItem(SALON_KEY, JSON.stringify(res.salon));
          this.salonSubject.next(res.salon);
        } else {
          localStorage.removeItem(SALON_KEY);
          this.salonSubject.next(null);
        }
        this.syncDocumentTitle(res.salon);
      })
    );
  }

  // Super Admin endpoints (creating & managing salons)
  listAllSalons(): Observable<SalonSummaryDto[]> {
    return this.http.get<SalonSummaryDto[]>('/api/super-admin/salons');
  }

  createSalon(req: CreateSalonRequest): Observable<SalonSummaryDto> {
    return this.http.post<SalonSummaryDto>('/api/super-admin/salons', req);
  }

  updateSalonStatus(salonId: string, status: SalonStatus): Observable<SalonSummaryDto> {
    return this.http.patch<SalonSummaryDto>(`/api/super-admin/salons/${salonId}/status`, { status });
  }

  // Salon owner/manager endpoints
  updateSalonProfile(req: SalonProfileUpdateRequest): Observable<SalonDto> {
    return this.http.put<SalonDto>('/api/salon/profile', req).pipe(
      tap(salon => {
        localStorage.setItem(SALON_KEY, JSON.stringify(salon));
        this.salonSubject.next(salon);
        this.syncDocumentTitle(salon);
      })
    );
  }

  getSalonUsers(): Observable<UserDto[]> {
    return this.http.get<UserDto[]>('/api/salon/users');
  }

  createSalonUser(req: CreateSalonUserRequest): Observable<UserDto> {
    return this.http.post<UserDto>('/api/salon/users', req);
  }

  toggleSalonUserActive(userId: string): Observable<UserDto> {
    return this.http.patch<UserDto>(`/api/salon/users/${userId}/toggle-active`, {});
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.post<void>('/api/auth/change-password', { currentPassword, newPassword });
  }

  logout(redirect = true): void {
    const rt = this.refreshToken;
    this.clearSession();
    if (rt) {
      this.http.post('/api/auth/logout', { refreshToken: rt }).subscribe({ error: () => {} });
    }
    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  clearSession(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(SALON_KEY);
    this.userSubject.next(null);
    this.salonSubject.next(null);
    this.syncDocumentTitle(null);
  }

  private persistSession(res: AuthResponse): void {
    if (res.accessToken) {
      localStorage.setItem(ACCESS_TOKEN_KEY, res.accessToken);
    }
    if (res.refreshToken) {
      localStorage.setItem(REFRESH_TOKEN_KEY, res.refreshToken);
    }
    if (res.user) {
      localStorage.setItem(USER_KEY, JSON.stringify(res.user));
      this.userSubject.next(res.user);
    }
    if (res.salon) {
      localStorage.setItem(SALON_KEY, JSON.stringify(res.salon));
      this.salonSubject.next(res.salon);
    } else {
      localStorage.removeItem(SALON_KEY);
      this.salonSubject.next(null);
    }
    this.syncDocumentTitle(res.salon);
  }

  private syncDocumentTitle(salon: SalonDto | null): void {
    if (salon?.name) {
      this.titleService.setTitle(`${salon.name} — Salon`);
    } else if (this.isSuperAdmin()) {
      this.titleService.setTitle('Super Admin — Salon SaaS');
    } else {
      this.titleService.setTitle('Salon SaaS');
    }
  }

  private readStored<T>(key: string): T | null {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) as T : null;
    } catch {
      return null;
    }
  }
}
