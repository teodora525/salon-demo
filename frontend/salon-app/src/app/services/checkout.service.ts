import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type CheckoutRequest = {
  appointmentId: string;
  paymentMethod: 'CASH' | 'CREDIT_CARD';
  products: { productId: string; quantity: number }[];
  notes?: string;
};

export type CheckoutResponse = {
  invoiceId: string;
  invoiceNumber: string;
  appointmentId: string;
  totalAmount: number;
  lineItems: { itemType: string; itemName: string; quantity: number; unitPrice: number; subtotal: number }[];
};

@Injectable({ providedIn: 'root' })
export class CheckoutService {
  private baseUrl = '/api/checkout';

  constructor(private http: HttpClient) {}

  checkout(req: CheckoutRequest): Observable<CheckoutResponse> {
    return this.http.post<CheckoutResponse>(this.baseUrl, req);
  }
}
