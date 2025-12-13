export type Gender = 'MUSKI' | 'ZENSKI';

export interface Client {
  id?: number;
  name: string;
  lastName: string;
  gender: Gender;
  phoneNumber: string;
  birthDate?: string; // YYYY-MM-DD
  note?: string;
}
