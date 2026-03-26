export interface Client {
  id?: string;
  firstName: string;
  lastName: string;
  gender: Gender;
  phoneNumber: string;
  dateOfBirth?: string; // YYYY-MM-DD
  hairdresserNotes?: string;
  active?: boolean;
}

export enum Gender {
  MUSKI = 'MUSKI',
  ZENSKI = 'ZENSKI',
}
