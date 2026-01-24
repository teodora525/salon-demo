export type ClientHistoryType = 'SERVICE' | 'PRODUCT';

export interface ClientHistoryItemDto {
  type: ClientHistoryType;
  reservationId: number;
  invoiceId?: number | null;
  refId?: number | null;

  name: string;
  quantity?: number | null;
  unitPrice?: number | null;
  lineTotal?: number | null;

  date: string; // ISO string
  status: 'SCHEDULED' | 'COMPLETED' | 'CANCELED' | 'NO_SHOW' | string;

  employeeName?: string | null;
  employeeLastName?: string | null;

  paid: boolean;
  paymentMethod?: string | null;
}
