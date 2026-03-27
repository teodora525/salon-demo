
export interface Employee {
  id?: string;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  role: EmployeeRole;
  patronSaintDay?: string;  // e.g. "Sveti Nikola (19.12.)"
  active?: boolean;
}

export enum EmployeeRole {
  ADMINISTRATOR = 'ADMINISTRATOR',
  HAIRDRESSER = 'HAIRDRESSER',
  ASSISTANT_HAIRDRESSER = 'ASSISTANT_HAIRDRESSER'
}
