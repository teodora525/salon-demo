
export interface Employee {
  id?: number;
  name: string;
  lastName: string;
  phoneNumber: string;
  role: EmployeeRole;
  slava?: string;     // YYYY-MM-DD
  vacation?: string;  // YYYY-MM-DD
  active?: boolean;
}

export enum EmployeeRole {
  ADMIN = 'ADMIN',
  FRIZER = 'FRIZER',
  POMOCNI_FRIZER = 'POMOCNI_FRIZER'
}
