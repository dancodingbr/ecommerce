import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { JwtHelperService } from '@auth0/angular-jwt';
import { BehaviorSubject } from 'rxjs/internal/BehaviorSubject';
import { Observable } from 'rxjs/internal/Observable';
import { tap } from 'rxjs/internal/operators/tap';
import { AuthResponse } from '../interfaces/auth-response';
import { RegisterRequest } from '../interfaces/register-request';

@Injectable({
  providedIn: 'root',
})
export class Auth {
  // Point to API Gateway, not directly to Auth Service
  private apiUrl = 'http://localhost:8080/auth';

  // TODO: User id needs to be populated after login
  readonly currentUser = signal({
    id: 'user-001',
    name: 'John Doe',
    email: 'user-001@example.com',
  });

  // Track login status for the UI (Show Login vs Logout button)
  private isLoggedInSubject = new BehaviorSubject<boolean>(this.hasToken());
  public isLoggedIn$ = this.isLoggedInSubject.asObservable();

  private http = inject(HttpClient);

  private jwtHelper = new JwtHelperService();

  login(username: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/login`, { username, password }).pipe(
      tap((response) => {
        // Save tokens to LocalStorage
        localStorage.setItem('access_token', response.access_token);
        localStorage.setItem('refresh_token', response.refresh_token);
        this.isLoggedInSubject.next(true);
      })
    );
  }

  register(registerRequest: RegisterRequest): Observable<any> {
    return this.http.post<RegisterRequest>(`${this.apiUrl}/register`, registerRequest);
  }

  logout(): void {
    localStorage.removeItem('access_token');
    localStorage.removeItem('refresh_token');
    this.isLoggedInSubject.next(false);
  }

  getToken(): string | null {
    return localStorage.getItem('access_token');
  }

  private hasToken(): boolean {
    return !!localStorage.getItem('access_token');
  }

  isLoggedIn(): boolean {
    const token = this.getToken();

    if (!token) {
      return false;
    }

    try {
      // Check if the token is expired
      // isTokenExpired returns true if expired, false if valid
      return !this.jwtHelper.isTokenExpired(token);
    } catch (error) {
      // If the token is malformed or invalid, treat as logged out
      return false;
    }
  }

  getUsername() {
    const token = this.getToken();
    if (token) {
      const decoded: any = this.jwtHelper.decodeToken(token);
      // 'preferred_username' is the standard Keycloak claim
      return decoded?.preferred_username || 'User';
    }
    return '';
  }
}
