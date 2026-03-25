export type ReservationStatus = 'SCHEDULED' | 'CANCELED' | 'COMPLETED';

export interface ReservationDto {
  id?: string;

  clientId: string;
  clientName?: string;
  clientPhone?: string;

  employeeId: string;
  employeeName?: string;

  serviceId: string;
  serviceName?: string;
  serviceDuration?: number;

  startTime: string; // ISO: YYYY-MM-DDTHH:mm:ss
  endTime: string;   // ISO

  status?: ReservationStatus;
  note?: string;
  servicePrice?: number;
  paid?: boolean;


}
