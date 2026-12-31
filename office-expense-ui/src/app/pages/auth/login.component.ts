import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { extractErrorMessage } from '../../models/models';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  template: `
    <div class="auth-page">
      <div class="auth-card">
        <div class="auth-brand">
          <div class="auth-mark">
            <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M3 21h18"/><path d="M5 21V7l7-4 7 4v14"/><path d="M9 10h6"/><path d="M9 14h6"/>
            </svg>
          </div>
          <div>
            <h1>Office Expenditure System</h1>
            <p>Module 3 &bull; Common Portal Sign In</p>
          </div>
        </div>

        @if (errorMsg()) {
          <div class="alert alert-error" style="margin-bottom: 14px;">
            <span>{{ errorMsg() }}</span>
          </div>
        }

        <form [formGroup]="loginForm" (ngSubmit)="onLogin()" novalidate>
          <div class="form-group" style="margin-bottom: 14px;">
            <label for="login-email">Email Address</label>
            <input id="login-email" type="email" formControlName="email" placeholder="name@office.com" autocomplete="username" />
            @if (loginForm.controls.email.touched && loginForm.controls.email.invalid) {
              <span class="field-error">Enter a valid email address.</span>
            }
          </div>

          <div class="form-group" style="margin-bottom: 18px;">
            <label for="login-password">Password</label>
            <input id="login-password" type="password" formControlName="password" placeholder="Enter password" autocomplete="current-password" />
            @if (loginForm.controls.password.touched && loginForm.controls.password.invalid) {
              <span class="field-error">Password is required.</span>
            }
          </div>

          <button type="submit" class="btn btn-primary auth-submit" [disabled]="loading()">
            {{ loading() ? 'Signing in...' : 'Sign In' }}
          </button>
        </form>

        <div class="demo-box">
          <div class="demo-title">Demo Accounts (Password: <strong>pass123</strong>)</div>
          <div class="demo-list">
            <div class="demo-item">
              <span class="badge badge-verified">EMPLOYEE</span>
              <span class="demo-email">employee&#64;office.com</span>
              <button type="button" class="btn btn-secondary btn-sm" (click)="fillDemo('employee@office.com')">Fill</button>
            </div>
            <div class="demo-item">
              <span class="badge badge-pending">HR</span>
              <span class="demo-email">hr&#64;office.com</span>
              <button type="button" class="btn btn-secondary btn-sm" (click)="fillDemo('hr@office.com')">Fill</button>
            </div>
            <div class="demo-item">
              <span class="badge badge-paid">ADMIN</span>
              <span class="demo-email">admin&#64;office.com</span>
              <button type="button" class="btn btn-secondary btn-sm" (click)="fillDemo('admin@office.com')">Fill</button>
            </div>
            <div class="demo-item">
              <span class="badge badge-paid">FINANCE_HEAD</span>
              <span class="demo-email">finance&#64;office.com</span>
              <button type="button" class="btn btn-secondary btn-sm" (click)="fillDemo('finance@office.com')">Fill</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .auth-page {
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px 16px;
      background: linear-gradient(180deg, #f3f6fa 0%, #e8eef4 100%);
    }

    .auth-card {
      width: 100%;
      max-width: 460px;
      background: #ffffff;
      border: 1px solid #e2e8f0;
      border-top: 4px solid #2e6485;
      border-radius: 14px;
      padding: 28px 28px 24px;
      box-shadow: 0 12px 32px rgba(15, 23, 42, 0.08), 0 2px 6px rgba(15, 23, 42, 0.04);
    }

    .auth-brand {
      display: flex;
      align-items: center;
      gap: 14px;
      margin-bottom: 20px;
    }

    .auth-mark {
      width: 44px;
      height: 44px;
      border-radius: 11px;
      background: linear-gradient(135deg, #2e6485 0%, #437fa3 100%);
      color: #ffffff;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
      box-shadow: 0 4px 10px rgba(46, 100, 133, 0.24);
    }

    .auth-brand h1 {
      margin: 0;
      font-size: 19px;
      font-weight: 700;
      color: #0f172a;
      letter-spacing: -0.02em;
    }

    .auth-brand p {
      margin: 2px 0 0;
      font-size: 12.5px;
      color: #64748b;
    }

    .auth-submit {
      width: 100%;
      padding: 10px 16px;
      font-size: 14px;
    }

    .demo-box {
      margin-top: 20px;
      padding-top: 16px;
      border-top: 1px solid #e9eef5;
    }

    .demo-title {
      font-size: 12px;
      color: #64748b;
      margin-bottom: 10px;
    }

    .demo-list {
      display: flex;
      flex-direction: column;
      gap: 7px;
    }

    .demo-item {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 10px;
      padding: 6px 10px;
      background: #f8fafc;
      border: 1px solid #e9eef5;
      border-radius: 8px;
    }

    .demo-email {
      flex: 1;
      font-size: 12px;
      color: #334155;
      font-family: 'Consolas', 'Courier New', monospace;
    }
  `]
})
export class LoginComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMsg = signal('');

  readonly loginForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]]
  });

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      this.router.navigate([this.auth.defaultRoute()]);
    }
  }

  fillDemo(email: string): void {
    this.loginForm.patchValue({ email, password: 'pass123' });
    this.errorMsg.set('');
  }

  onLogin(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.errorMsg.set('');

    const { email, password } = this.loginForm.getRawValue();
    this.auth.login(email, password).subscribe({
      next: res => {
        this.loading.set(false);
        this.router.navigate([this.auth.defaultRoute(res.role)]);
      },
      error: err => {
        this.loading.set(false);
        this.errorMsg.set(extractErrorMessage(err));
      }
    });
  }
}
