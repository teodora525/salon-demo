export type DayOfWeek =
  | 'MONDAY' | 'TUESDAY' | 'WEDNESDAY'
  | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export type ShiftType = 'FIRST_SHIFT' | 'SECOND_SHIFT' | 'BOTH_SHIFT' | 'NOT_WORKING';

export interface ShiftAssignmentDto {
  id?: number;
  employeeId: string;
  employeeName?: string;
  dayOfWeek: DayOfWeek;
  shift: ShiftType;
}
