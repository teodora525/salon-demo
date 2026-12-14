export type UserRole = 'SUPER_ADMIN' | 'SALON_OWNER' | 'MANAGER' | 'STAFF';
export type SalonStatus = 'TRIAL' | 'ACTIVE' | 'SUSPENDED' | 'CANCELED';

export interface UserDto {
  id: string;
  salonId: string | null;
  employeeId?: string | null;
  email: string;
  firstName: string;
  lastName: string;
  role: UserRole;
  active: boolean;
  lastLoginAt?: string;
}

export interface SalonDto {
  id: string;
  name: string;
  slug: string;
  phone?: string;
  address?: string;
  logoUrl?: string;
  currency: string;
  timezone: string;
  status: SalonStatus;
  maxWorkersShift1?: number;
  maxWorkersShift2?: number;
}

export interface AuthResponse {
  accessToken: string | null;
  refreshToken: string | null;
  user: UserDto;
  salon: SalonDto | null;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface CreateSalonRequest {
  salonName: string;
  salonPhone?: string;
  salonAddress?: string;
  currency?: string;
  firstName: string;
  lastName: string;
  email: string;
  password: string;
}

export interface SalonSummaryDto {
  id: string;
  name: string;
  slug: string;
  phone?: string;
  address?: string;
  currency: string;
  status: SalonStatus;
  active: boolean;
  ownerEmail: string;
  ownerName: string;
  userCount: number;
  createdAt?: string;
}

export interface SalonProfileUpdateRequest {
  name: string;
  phone?: string;
  address?: string;
  logoUrl?: string;
  currency: string;
  timezone: string;
}

export interface CreateSalonUserRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  role: UserRole;
  employeeId?: string | null;
}
