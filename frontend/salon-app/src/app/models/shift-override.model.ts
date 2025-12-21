export type ShiftType = 'FIRST' | 'SECOND' | 'OFF';

export interface ShiftOverrideDto {
  id?: number;
  employeeId: number;
  date: string;   // 'YYYY-MM-DD'
  shift: ShiftType;
}
