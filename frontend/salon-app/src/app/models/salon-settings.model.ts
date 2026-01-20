export interface SalonSettingsDto {
  worksSunday: boolean;

  firstShiftStart: string;  // "HH:mm"
  firstShiftEnd: string;

  secondShiftStart: string;
  secondShiftEnd: string;
}
