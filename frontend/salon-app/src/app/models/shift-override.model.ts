export type ShiftType = 'FIRST' | 'SECOND' | 'OFF' | 'BOTH';

export interface ShiftOverrideDto {
  id?: number;
  employeeId: number;
  date: string;   // 'YYYY-MM-DD'
  shift: ShiftType;
}
