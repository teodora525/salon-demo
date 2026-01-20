export type DayOfWeek =
  | 'MONDAY'
  | 'TUESDAY'
  | 'WEDNESDAY'
  | 'THURSDAY'
  | 'FRIDAY'
  | 'SATURDAY'
  | 'SUNDAY';

export interface SalonHoursDto {
  date?: string | null;

  open: boolean;

  firstShiftStart: string | null;
  firstShiftEnd: string | null;

  secondShiftStart: string | null;
  secondShiftEnd: string | null;

  override: boolean;
  note?: string | null;
}

export interface SalonHoursUpsertDto {
  open: boolean;

  firstShiftStart: string | null;
  firstShiftEnd: string | null;

  secondShiftStart: string | null;
  secondShiftEnd: string | null;

  note?: string | null;
}
