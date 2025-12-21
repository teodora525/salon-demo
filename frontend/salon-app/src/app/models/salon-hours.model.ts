export interface SalonHoursDto {
  date: string;
  open: boolean;
  startTime: string; // '08:00' ili '08:00:00'
  endTime: string;   // '20:00' ili '20:00:00'
  override: boolean;
  note?: string | null;
}
