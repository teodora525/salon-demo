import { Gender } from '../models/client.model';
import { EmployeeRole } from '../models/employee.model';

export const GENDER_LABELS: Record<string, string> = {
  [Gender.MALE]: 'Muški',
  [Gender.FEMALE]: 'Ženski',
};

export const ROLE_LABELS: Record<string, string> = {
  [EmployeeRole.ADMINISTRATOR]: 'Administrator',
  [EmployeeRole.HAIRDRESSER]: 'Frizer',
  [EmployeeRole.ASSISTANT_HAIRDRESSER]: 'Pomoćni frizer',
};

export const STATUS_LABELS: Record<string, string> = {
  SCHEDULED: 'Zakazano',
  CONFIRMED: 'Potvrđeno',
  PENDING_PAYMENT: 'Čeka naplatu',
  COMPLETED: 'Završeno',
  NO_SHOW: 'Nije došao/la',
  CANCELLED: 'Otkazano',
};

export const PAYMENT_METHOD_LABELS: Record<string, string> = {
  CASH: 'Keš',
  CREDIT_CARD: 'Kartica',
  CARD: 'Kartica',
};

export function genderLabel(value: string): string {
  return GENDER_LABELS[value] ?? value;
}

export function roleLabel(value: string): string {
  return ROLE_LABELS[value] ?? value;
}

export function statusLabel(value: string): string {
  return STATUS_LABELS[value] ?? value;
}

export function paymentMethodLabel(value: string): string {
  return PAYMENT_METHOD_LABELS[value] ?? value;
}
