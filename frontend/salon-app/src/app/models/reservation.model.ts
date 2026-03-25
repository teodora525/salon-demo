export type ReservationStatus = 'SCHEDULED' | 'CONFIRMED' | 'PENDING_PAYMENT' | 'COMPLETED' | 'NO_SHOW' | 'CANCELLED';

export interface ReservationDto {
  id?: string;

  clientId: string;
  clientName?: string;

  employeeId: string;
  employeeName?: string;

  serviceId: string;
  serviceName?: string;

  startTime: string; // ISO: YYYY-MM-DDTHH:mm:ss
  endTime: string;   // ISO

  baseDurationMinutes?: number;
  adjustmentMinutes?: number;
  totalDurationMinutes?: number;
  servicePriceAtBooking?: number;

  status?: ReservationStatus;
  note?: string;

  hasConflicts?: boolean;
}
