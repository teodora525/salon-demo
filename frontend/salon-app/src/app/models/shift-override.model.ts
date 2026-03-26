export type ShiftType = 'FIRST_SHIFT' | 'SECOND_SHIFT' | 'BOTH_SHIFT' | 'NOT_WORKING';

export interface ShiftOverrideDto {
  id?: number;
  employeeId: number;
  date: string;   // 'YYYY-MM-DD'
  shift: ShiftType;
}
