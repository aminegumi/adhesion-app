import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { LoginRequest, LoginResponse, User } from '../models';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly TOKEN_KEY = 'admin_auth_token';
  private readonly USER_KEY = 'admin_user';
  
  currentUser = signal<User | null>(null);
  isAuthenticated = signal<boolean>(false);

  constructor(
    private http: HttpClient,
    private router: Router
  ) {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USER_KEY);
    this.loadStoredAuth();
  }

  private loadStoredAuth(): void {
    const token = sessionStorage.getItem(this.TOKEN_KEY);
    const userJson = sessionStorage.getItem(this.USER_KEY);
    
    if (token && userJson) {
      try {
        const user = JSON.parse(userJson);
        this.currentUser.set(user);
        this.isAuthenticated.set(true);
      } catch {
        this.clearAuth();
      }
    }
  }

  login(credentials: LoginRequest): Observable<LoginResponse> {
    type ApiLogin = {token: string; user: {id: number; email: string; displayName: string; role: string; createdAt?: string; updatedAt?: string}};
    return this.http.post<ApiLogin>(`${environment.apiUrl}/auth/login`, credentials).pipe(
      map(response => {
        if (response.user.role !== 'ADMIN') {
          this.http.post(`${environment.apiUrl}/auth/logout`, {}, {headers: {Authorization: `Bearer ${response.token}`}}).subscribe({error: () => {}});
          throw new Error('Administrator access required');
        }
        const names = (response.user.displayName || '').split(' ');
        const user: User = {
          id: String(response.user.id), email: response.user.email,
          firstName: names.shift() || '', lastName: names.join(' '),
          role: 'ADMIN', createdAt: response.user.createdAt || '', updatedAt: response.user.updatedAt || ''
        };
        sessionStorage.setItem(this.TOKEN_KEY, response.token);
        sessionStorage.setItem(this.USER_KEY, JSON.stringify(user));
        this.currentUser.set(user);
        this.isAuthenticated.set(true);
        return {token: response.token, userId: user.id, email: user.email, role: user.role};
      })
    );
  }

  logout(): void {
    const token = this.getToken();
    if (token) this.http.post(`${environment.apiUrl}/auth/logout`, {}, {headers: {Authorization: `Bearer ${token}`}}).subscribe({error: () => {}});
    this.invalidateSession();
  }

  invalidateSession(): void {
    this.clearAuth();
    this.router.navigate(['/login']);
  }

  private clearAuth(): void {
    sessionStorage.removeItem(this.TOKEN_KEY);
    sessionStorage.removeItem(this.USER_KEY);
    this.currentUser.set(null);
    this.isAuthenticated.set(false);
  }

  getToken(): string | null {
    return sessionStorage.getItem(this.TOKEN_KEY);
  }
}
