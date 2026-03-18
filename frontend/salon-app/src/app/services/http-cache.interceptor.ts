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

  intercept(request: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    if (request.method !== 'GET') {
      // Invalidate cache on any mutation so reads reflect the latest state
      this.cache.clear();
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
