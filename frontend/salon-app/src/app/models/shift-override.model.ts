export type ShiftType = 'FIRST_SHIFT' | 'SECOND_SHIFT' | 'BOTH_SHIFT' | 'NOT_WORKING' | 'CUSTOM';

export interface ShiftOverrideDto {
  id?: string | number;
  employeeId: string | number;
  date: string;   // 'YYYY-MM-DD'
  shift?: ShiftType;
  shiftType?: ShiftType;
  shiftDefinitionId?: string | null;
  customStartTime?: string | null;
  customEndTime?: string | null;
}
