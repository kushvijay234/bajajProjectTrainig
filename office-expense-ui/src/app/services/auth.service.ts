import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

export interface RoleInfo {
  id: number;
  roleName: string;
  description?: string;
}

export interface AuthUser {
  id: number;
  employeeCode: string;
  fullName: string;
  email: string;
  department: string;
  role: string;
}

export interface LoginResponse extends AuthUser {
  token: string;
}

export interface RegisterRequest {
  employeeCode: string;
  fullName: string;
  email: string;
  password: string;
  roleName: string;
  department: string;
}

const TOKEN_KEY = 'office_auth_token';
const USER_KEY = 'office_auth_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly baseUrl = '/api/v1/auth';

  readonly token = signal<string | null>(this.readToken());
  readonly user = signal<AuthUser | null>(this.readUser());
  readonly isLoggedIn = computed(() => !!this.token() && !!this.user());
  readonly role = computed(() => this.user()?.role ?? null);

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.baseUrl}/login`, { email, password }).pipe(
      tap(res => {
        const user: AuthUser = {
          id: res.id,
          employeeCode: res.employeeCode,
          fullName: res.fullName,
          email: res.email,
          department: res.department,
          role: res.role
        };
        localStorage.setItem(TOKEN_KEY, res.token);
        localStorage.setItem(USER_KEY, JSON.stringify(user));
        this.token.set(res.token);
        this.user.set(user);
      })
    );
  }

  register(payload: RegisterRequest): Observable<unknown> {
    return this.http.post(`${this.baseUrl}/register`, payload);
  }

  getRoles(): Observable<RoleInfo[]> {
    return this.http.get<RoleInfo[]>(`${this.baseUrl}/roles`);
  }

  logout(redirect = true): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this.token.set(null);
    this.user.set(null);
    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  hasRole(...roles: string[]): boolean {
    const current = this.role();
    return !!current && roles.includes(current);
  }

  defaultRoute(role: string | null = this.role()): string {
    switch (role) {
      case 'FINANCE_HEAD':
        return '/finance/dashboard';
      case 'EMPLOYEE':
        return '/employee/claims';
      case 'HR':
        return '/hr/expenses';
      case 'ADMIN':
        return '/admin/expenses';
      default:
        return '/login';
    }
  }

  private readToken(): string | null {
    try {
      return localStorage.getItem(TOKEN_KEY);
    } catch {
      return null;
    }
  }

  private readUser(): AuthUser | null {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? (JSON.parse(raw) as AuthUser) : null;
    } catch {
      return null;
    }
  }
}
