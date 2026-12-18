export type DayOfWeek =
  | 'MONDAY' | 'TUESDAY' | 'WEDNESDAY'
  | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY';

export type ShiftType = 'FIRST_SHIFT' | 'SECOND_SHIFT' | 'BOTH_SHIFT' | 'NOT_WORKING' | 'CUSTOM';

export interface ShiftDefinitionDto {
  id: string;
  name: string;
  shiftType?: ShiftType;
  startTime: string; // "HH:mm" or "HH:mm:ss"
  endTime: string;   // "HH:mm" or "HH:mm:ss"
  color: string;
  sortOrder?: number;
  active?: boolean;
}

export interface ShiftDefinitionRequest {
  name: string;
  startTime: string; // "HH:mm"
  endTime: string;   // "HH:mm"
  color: string;
}

export interface ShiftAssignmentDto {
  id?: string | number;
  employeeId: string;
  employeeName?: string;
  dayOfWeek: DayOfWeek;
  shift?: ShiftType;
  shiftType?: ShiftType;
  shiftDefinitionId?: string | null;
  shiftName?: string | null;
  shiftColor?: string | null;
  customStartTime?: string | null;
  customEndTime?: string | null;
}

export interface ShiftAssignmentUpsertRequest {
  employeeId: string;
  dayOfWeek: DayOfWeek;
  shiftType: ShiftType;
  shiftDefinitionId?: string | null;
  customStartTime?: string | null;
  customEndTime?: string | null;
}
