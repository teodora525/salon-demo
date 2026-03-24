import { Injectable } from '@angular/core';
import {
  HttpRequest,
  HttpHandler,
  HttpEvent,
  HttpInterceptor,
  HttpErrorResponse
} from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';

@Injectable()
export class AdminAuthInterceptor implements HttpInterceptor {

  intercept(request: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    // Only intercept requests to admin endpoints
    if (request.url.includes('/api/admin/')) {
      let pin = localStorage.getItem('adminPin');
      
      // Clone the request and add the custom header
      let authReq = request;
      if (pin) {
        authReq = request.clone({
          setHeaders: {
            'X-Admin-PIN': pin
          }
        });
      }

      return next.handle(authReq).pipe(
        catchError((error: HttpErrorResponse) => {
          // If we get an Unauthorized error, the PIN might be wrong or missing on the server
          if (error.status === 401) {
            localStorage.removeItem('adminPin');
            // If they are unauthorized, reload the page to show the login screen again
            if (window.location.pathname !== '/') {
              window.location.reload();
            }
          }
          return throwError(() => error);
        })
      );
    }
    
    // Pass through non-admin requests unchanged
    return next.handle(request);
  }
}
