export interface ClientHistoryItemDto {
  id: string;
  clientId: string;
  clientName: string;
  employeeId: string;
  employeeName: string;
  serviceId: string;
  serviceName: string;
  startTime: string; // ISO string
  endTime: string;
  baseDurationMinutes: number;
  adjustmentMinutes: number;
  totalDurationMinutes: number;
  servicePriceAtBooking: number | null;
  status: string;
  note?: string | null;
  hasConflicts: boolean;
}
