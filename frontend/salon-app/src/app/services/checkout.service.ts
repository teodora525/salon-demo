import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type CheckoutRequest = {
  reservationId: string;
  paymentMethod: 'CASH' | 'CARD';
  products: { productId: string; quantity: number }[];
};

export type CheckoutResponse = {
  invoiceId: number;
  total: number;
};

@Injectable({ providedIn: 'root' })
export class CheckoutService {
  private baseUrl = '/api/checkout';

  constructor(private http: HttpClient) {}

  checkout(req: CheckoutRequest): Observable<CheckoutResponse> {
    return this.http.post<CheckoutResponse>(this.baseUrl, req);
  }
}
