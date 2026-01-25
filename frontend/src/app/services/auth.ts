import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { JwtHelperService } from '@auth0/angular-jwt';
import { BehaviorSubject } from 'rxjs/internal/BehaviorSubject';
import { Observable } from 'rxjs/internal/Observable';
import { tap } from 'rxjs/internal/operators/tap';
import { environment } from '../../environments/environment';
import { AuthResponse } from '../interfaces/auth-response';
import { RegisterRequest } from '../interfaces/register-request';

@Injectable({
  providedIn: 'root',
})
export class Auth {
  private http = inject(HttpClient);
  private jwtHelper = new JwtHelperService();

  // Point to API Gateway, not directly to Auth Service
  private apiUrl = `${environment.apiUrl}/auth`;

  public currentUser = signal<any>(this.decodeUserFromToken());

  // Track login status for the UI (Show Login vs Logout button)
  private isLoggedInSubject = new BehaviorSubject<boolean>(this.hasToken());
  public isLoggedIn$ = this.isLoggedInSubject.asObservable();

  login(username: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/login`, { username, password }).pipe(
      tap((response) => {
        // Save tokens to LocalStorage
        localStorage.setItem('access_token', response.access_token);
        localStorage.setItem('refresh_token', response.refresh_token);

        // Update the signal after successful login
        this.currentUser.set(this.decodeUserFromToken());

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

    // Reset the signal on logout
    this.currentUser.set(null);

    this.isLoggedInSubject.next(false);
  }

  getToken(): string | null {
    return localStorage.getItem('access_token');
  }

  private hasToken(): boolean {
    return !!localStorage.getItem('access_token');
  }

  isLoggedIn(): boolean {
    const token = localStorage.getItem('access_token');
    const refreshToken = localStorage.getItem('refresh_token');

    const hasValidAccessToken = token && !this.jwtHelper.isTokenExpired(token);
    const canRefreshSession = !!refreshToken;

    return hasValidAccessToken || canRefreshSession;
  }

  private decodeUserFromToken() {
    const token = localStorage.getItem('access_token');
    if (token && this.jwtHelper && !this.jwtHelper.isTokenExpired(token)) {
      const decoded: any = this.jwtHelper.decodeToken(token);
      return {
        id: decoded?.sub,
        firstName: decoded?.firstName || decoded?.given_name,
        lastName: decoded?.lastName || decoded?.family_name,
        username: decoded?.preferred_username || decoded?.username,
        email: decoded?.email,
      };
    }
    return null;
  }

  refreshToken(): Observable<AuthResponse> {
    const refreshToken = localStorage.getItem('refresh_token'); // [cite: 11]

    return this.http.post<AuthResponse>(`${this.apiUrl}/refresh`, { refreshToken }).pipe(
      tap((response) => {
        // Store the new tokens [cite: 11]
        localStorage.setItem('access_token', response.access_token);
        localStorage.setItem('refresh_token', response.refresh_token);

        // Update user signal in case claims changed
        this.currentUser.set(this.decodeUserFromToken()); // [cite: 11]
      })
    );
  }
}
