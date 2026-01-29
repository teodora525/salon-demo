export type DayOfWeek =
  | 'MONDAY' | 'TUESDAY' | 'WEDNESDAY'
  | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export type ShiftType = 'FIRST' | 'SECOND' | 'OFF' | 'BOTH';

export interface ShiftAssignmentDto {
  id?: number;
  employeeId: number;
  employeeName?: string;
  dayOfWeek: DayOfWeek;
  shift: ShiftType;
}
