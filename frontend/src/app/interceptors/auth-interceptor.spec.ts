import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HttpInterceptorFn, HttpRequest, HttpHandlerFn, HttpResponse } from '@angular/common/http';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { of } from 'rxjs';

import { authInterceptor } from './auth-interceptor';
import { Auth } from '../services/auth';

describe('authInterceptor', () => {
  const interceptor: HttpInterceptorFn = (req, next) =>
    TestBed.runInInjectionContext(() => authInterceptor(req, next));

  let authServiceSpy: jasmine.SpyObj<Auth>;

  beforeEach(() => {
    localStorage.clear();

    authServiceSpy = jasmine.createSpyObj('Auth', ['refreshToken', 'logout', 'isLoggedIn']);

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: Auth, useValue: authServiceSpy },
      ],
    });
  });

  afterEach(() => {
    localStorage.clear();
    const httpMock = TestBed.inject(HttpTestingController);
    httpMock.verify();
  });

  it('should be created', () => {
    expect(interceptor).toBeTruthy();
  });

  it('should add Authorization header when token exists and route is not public', () => {
    localStorage.setItem('access_token', 'test-bearer-token');

    const mockReq = new HttpRequest('GET', '/api/cart/user1');
    const mockNext: HttpHandlerFn = (req) => {
      expect(req.headers.get('Authorization')).toBe('Bearer test-bearer-token');
      return of(new HttpResponse({ status: 200 }));
    };

    TestBed.runInInjectionContext(() => authInterceptor(mockReq, mockNext)).subscribe();
  });

  it('should NOT add Authorization header when no token exists', () => {
    localStorage.clear();

    const mockReq = new HttpRequest('GET', '/api/cart/user1');
    const mockNext: HttpHandlerFn = (req) => {
      expect(req.headers.get('Authorization')).toBeNull();
      return of(new HttpResponse({ status: 200 }));
    };

    TestBed.runInInjectionContext(() => authInterceptor(mockReq, mockNext)).subscribe();
  });

  it('should NOT add Authorization header for auth/login routes even with token', () => {
    localStorage.setItem('access_token', 'test-bearer-token');

    const mockReq = new HttpRequest('POST', '/auth/login', {});
    const mockNext: HttpHandlerFn = (req) => {
      expect(req.headers.get('Authorization')).toBeNull();
      return of(new HttpResponse({ status: 200 }));
    };

    TestBed.runInInjectionContext(() => authInterceptor(mockReq, mockNext)).subscribe();
  });

  it('should NOT add Authorization header for auth/register routes', () => {
    localStorage.setItem('access_token', 'test-bearer-token');

    const mockReq = new HttpRequest('POST', '/auth/register', {});
    const mockNext: HttpHandlerFn = (req) => {
      expect(req.headers.get('Authorization')).toBeNull();
      return of(new HttpResponse({ status: 200 }));
    };

    TestBed.runInInjectionContext(() => authInterceptor(mockReq, mockNext)).subscribe();
  });

  it('should NOT add Authorization header for GET requests to /api/products', () => {
    localStorage.setItem('access_token', 'test-bearer-token');

    const mockReq = new HttpRequest('GET', '/api/products');
    const mockNext: HttpHandlerFn = (req) => {
      expect(req.headers.get('Authorization')).toBeNull();
      return of(new HttpResponse({ status: 200 }));
    };

    TestBed.runInInjectionContext(() => authInterceptor(mockReq, mockNext)).subscribe();
  });
});
