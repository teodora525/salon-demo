import { Injectable } from '@angular/core';
import {
  HttpRequest,
  HttpHandler,
  HttpEvent,
  HttpInterceptor,
  HttpResponse
} from '@angular/common/http';
import { Observable, of, tap } from 'rxjs';

const TTL_MS = 30_000; // 30 seconds

interface CacheEntry {
  response: HttpResponse<any>;
  expiry: number;
}

@Injectable()
export class CacheInterceptor implements HttpInterceptor {
  private cache = new Map<string, CacheEntry>();
  private lastAuthToken: string | null = null;

  private shouldBypassCache(request: HttpRequest<any>): boolean {
    const url = request.url;
    if (url.includes('/api/auth/')) return true;
    if (url.includes('/api/salon/')) return true;
    if (url.includes('/api/admin/')) return true;
    if (url.includes('/api/appointments')) return true;
    if (url.includes('/history')) return true;
    return false;
  }

  intercept(request: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    // Clear cache whenever the authenticated user/tenant token changes
    const currentToken = localStorage.getItem('salon_access_token');
    if (currentToken !== this.lastAuthToken) {
      this.cache.clear();
      this.lastAuthToken = currentToken;
    }

    if (request.method !== 'GET') {
      this.cache.clear();
      return next.handle(request);
    }

    if (this.shouldBypassCache(request)) {
      return next.handle(request);
    }

    const key = request.urlWithParams;
    const entry = this.cache.get(key);
    if (entry && Date.now() < entry.expiry) {
      return of(entry.response);
    }
    this.cache.delete(key);

    return next.handle(request).pipe(
      tap(event => {
        if (event instanceof HttpResponse) {
          this.cache.set(key, { response: event, expiry: Date.now() + TTL_MS });
        }
      })
    );
  }
}
