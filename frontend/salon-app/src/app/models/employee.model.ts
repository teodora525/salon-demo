
export interface Employee {
  id?: string;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  role: EmployeeRole;
  patronSaintDay?: string;  // YYYY-MM-DD
  active?: boolean;
}

export enum EmployeeRole {
  ADMIN = 'ADMIN',
  FRIZER = 'FRIZER',
  POMOCNI_FRIZER = 'POMOCNI_FRIZER'
}
