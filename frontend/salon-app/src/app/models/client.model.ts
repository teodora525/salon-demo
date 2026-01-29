export interface Client {
  id?: number;
  name: string;
  lastName: string;
  gender: Gender;
  phoneNumber: string;
  birthDate?: string; // YYYY-MM-DD
  note?: string;
  active?: boolean;
}

export enum Gender {
  MUSKI = 'MUSKI',
  ZENSKI = 'ZENSKI',
}
