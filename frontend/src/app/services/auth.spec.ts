import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';

import { Auth } from './auth';
import { environment } from '../../environments/environment';

/**
 * A minimal valid JWT (header.payload.signature) with no expiry (exp: 9999999999).
 * Payload: { sub: "user-1", preferred_username: "testuser", email: "test@test.com", exp: 9999999999 }
 */
const MOCK_JWT =
  'eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9' +
  '.eyJzdWIiOiJ1c2VyLTEiLCJwcmVmZXJyZWRfdXNlcm5hbWUiOiJ0ZXN0dXNlciIsImVtYWlsIjoidGVzdEB0ZXN0LmNvbSIsImV4cCI6OTk5OTk5OTk5OX0' +
  '.signature';

describe('Auth', () => {
  let service: Auth;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideHttpClient(),
        provideHttpClientTesting(),
        Auth,
      ],
    });

    service = TestBed.inject(Auth);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('login()', () => {
    it('should call HttpClient POST with correct credentials', () => {
      const mockResponse = {
        access_token: MOCK_JWT,
        refresh_token: 'mock-refresh-token',
        expires_in: 3600,
        token_type: 'Bearer',
      };

      service.login('testuser', 'testpass').subscribe((res) => {
        expect(res).toEqual(mockResponse);
      });

      const req = httpMock.expectOne(`${environment.apiUrl}/auth/login`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ username: 'testuser', password: 'testpass' });

      req.flush(mockResponse);
    });

    it('should store tokens in localStorage after successful login', () => {
      const mockResponse = {
        access_token: MOCK_JWT,
        refresh_token: 'mock-refresh-token',
        expires_in: 3600,
        token_type: 'Bearer',
      };

      service.login('user', 'pass').subscribe();

      const req = httpMock.expectOne(`${environment.apiUrl}/auth/login`);
      req.flush(mockResponse);

      expect(localStorage.getItem('access_token')).toBe(MOCK_JWT);
      expect(localStorage.getItem('refresh_token')).toBe('mock-refresh-token');
    });

    it('should update isLoggedIn$ to true after successful login', (done) => {
      const mockResponse = {
        access_token: MOCK_JWT,
        refresh_token: 'mock-refresh-token',
        expires_in: 3600,
        token_type: 'Bearer',
      };

      const values: boolean[] = [];
      service.isLoggedIn$.subscribe((val) => values.push(val));

      service.login('user', 'pass').subscribe({
        complete: () => {
          // After login completes, the latest emission should be true
          expect(values[values.length - 1]).toBeTrue();
          done();
        },
      });

      const req = httpMock.expectOne(`${environment.apiUrl}/auth/login`);
      req.flush(mockResponse);
    });
  });

  describe('logout()', () => {
    it('should clear access_token from localStorage', () => {
      localStorage.setItem('access_token', MOCK_JWT);
      localStorage.setItem('refresh_token', 'some-refresh');

      service.logout();

      expect(localStorage.getItem('access_token')).toBeNull();
    });

    it('should clear refresh_token from localStorage', () => {
      localStorage.setItem('access_token', MOCK_JWT);
      localStorage.setItem('refresh_token', 'some-refresh');

      service.logout();

      expect(localStorage.getItem('refresh_token')).toBeNull();
    });

    it('should update isLoggedIn$ to false after logout', () => {
      const values: boolean[] = [];
      service.isLoggedIn$.subscribe((val) => values.push(val));

      service.logout();

      expect(values[values.length - 1]).toBeFalse();
    });

    it('should reset currentUser signal to null after logout', () => {
      service.logout();

      expect(service.currentUser()).toBeNull();
    });
  });

  describe('isLoggedIn()', () => {
    it('should return false when no token is present', () => {
      localStorage.clear();
      expect(service.isLoggedIn()).toBeFalse();
    });

    it('should return true when a refresh token is present (can refresh session)', () => {
      localStorage.setItem('refresh_token', 'valid-refresh-token');
      expect(service.isLoggedIn()).toBeTrue();
    });
  });

  describe('getToken()', () => {
    it('should return null when no token is stored', () => {
      localStorage.clear();
      expect(service.getToken()).toBeNull();
    });

    it('should return the stored access token', () => {
      localStorage.setItem('access_token', MOCK_JWT);
      expect(service.getToken()).toBe(MOCK_JWT);
    });
  });
});
