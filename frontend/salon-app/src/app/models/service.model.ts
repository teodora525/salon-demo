export interface SalonService {
  id?: string;
  code: string;
  name: string;
  baseDurationMinutes: number;
  price: number;
  active?: boolean;
}
