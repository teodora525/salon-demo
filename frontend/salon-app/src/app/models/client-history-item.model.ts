export interface ClientHistoryItemDto {
  id: string;
  itemType: 'SERVICE' | 'PRODUCT';
  date: string; // ISO string
  itemName: string;
  quantity: number;
  unitPrice: number | null;
  totalPrice: number | null;
  employeeName: string;
  status: string;
  note?: string | null;
}
