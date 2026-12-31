import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService, RoleInfo } from '../../services/auth.service';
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

        <div class="auth-tabs">
          <button type="button" class="auth-tab" [class.active]="mode() === 'login'" (click)="switchMode('login')">
            Sign In
          </button>
          <button type="button" class="auth-tab" [class.active]="mode() === 'register'" (click)="switchMode('register')">
            Register Employee
          </button>
        </div>

        @if (errorMsg()) {
          <div class="alert alert-error" style="margin-bottom: 14px;">
            <span>{{ errorMsg() }}</span>
          </div>
        }

        @if (successMsg()) {
          <div class="alert alert-success" style="margin-bottom: 14px;">
            <span>{{ successMsg() }}</span>
          </div>
        }

        @if (mode() === 'login') {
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
        } @else {
          <form [formGroup]="registerForm" (ngSubmit)="onRegister()" novalidate>
            <div class="form-grid" style="grid-template-columns: 1fr 1fr; gap: 12px;">
              <div class="form-group">
                <label for="reg-code">Employee Code</label>
                <input id="reg-code" type="text" formControlName="employeeCode" placeholder="EMP-201" />
                @if (registerForm.controls.employeeCode.touched && registerForm.controls.employeeCode.invalid) {
                  <span class="field-error">Required.</span>
                }
              </div>

              <div class="form-group">
                <label for="reg-name">Full Name</label>
                <input id="reg-name" type="text" formControlName="fullName" placeholder="Full Name" />
                @if (registerForm.controls.fullName.touched && registerForm.controls.fullName.invalid) {
                  <span class="field-error">Required.</span>
                }
              </div>

              <div class="form-group full">
                <label for="reg-email">Email Address</label>
                <input id="reg-email" type="email" formControlName="email" placeholder="user@office.com" />
                @if (registerForm.controls.email.touched && registerForm.controls.email.invalid) {
                  <span class="field-error">Valid email required.</span>
                }
              </div>

              <div class="form-group">
                <label for="reg-pass">Password</label>
                <input id="reg-pass" type="password" formControlName="password" placeholder="Min 4 chars" />
                @if (registerForm.controls.password.touched && registerForm.controls.password.invalid) {
                  <span class="field-error">Min 4 characters.</span>
                }
              </div>

              <div class="form-group">
                <label for="reg-role">Role</label>
                <select id="reg-role" formControlName="roleName" (change)="syncDepartment()">
                  <option value="">Select role</option>
                  @for (r of roles(); track r.id) {
                    <option [value]="r.roleName">{{ r.roleName }}</option>
                  }
                </select>
                @if (registerForm.controls.roleName.touched && registerForm.controls.roleName.invalid) {
                  <span class="field-error">Select a role.</span>
                }
              </div>

              <div class="form-group full">
                <label for="reg-dept">Department</label>
                <input id="reg-dept" type="text" formControlName="department" placeholder="EMPLOYEE / HR / ADMIN / FINANCE" />
                @if (registerForm.controls.department.touched && registerForm.controls.department.invalid) {
                  <span class="field-error">Required.</span>
                }
              </div>
            </div>

            <button type="submit" class="btn btn-primary auth-submit" style="margin-top: 16px;" [disabled]="loading()">
              {{ loading() ? 'Creating account...' : 'Register Account' }}
            </button>
          </form>
        }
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

    .auth-tabs {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 4px;
      background: #edf2f7;
      padding: 4px;
      border-radius: 9px;
      margin-bottom: 18px;
    }

    .auth-tab {
      border: none;
      background: transparent;
      color: #475569;
      font-family: inherit;
      font-size: 13px;
      font-weight: 500;
      padding: 8px 10px;
      border-radius: 6px;
      cursor: pointer;
      transition: all 0.15s ease;
    }

    .auth-tab.active {
      background: #ffffff;
      color: #2e6485;
      font-weight: 600;
      box-shadow: 0 1px 3px rgba(15, 23, 42, 0.08);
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

  readonly mode = signal<'login' | 'register'>('login');
  readonly loading = signal(false);
  readonly errorMsg = signal('');
  readonly successMsg = signal('');
  readonly roles = signal<RoleInfo[]>([]);

  readonly loginForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]]
  });

  readonly registerForm = this.fb.nonNullable.group({
    employeeCode: ['', [Validators.required]],
    fullName: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(4)]],
    roleName: ['', [Validators.required]],
    department: ['', [Validators.required]]
  });

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      this.router.navigate([this.auth.defaultRoute()]);
      return;
    }
    this.loadRoles();
  }

  switchMode(mode: 'login' | 'register'): void {
    this.mode.set(mode);
    this.errorMsg.set('');
    this.successMsg.set('');
    if (mode === 'register' && this.roles().length === 0) {
      this.loadRoles();
    }
  }

  loadRoles(): void {
    this.auth.getRoles().subscribe({
      next: data => this.roles.set(data),
      error: () => {
        // Roles load error will show when user attempts to register if auth-service is down
      }
    });
  }

  fillDemo(email: string): void {
    this.loginForm.patchValue({ email, password: 'pass123' });
    this.errorMsg.set('');
  }

  syncDepartment(): void {
    const role = this.registerForm.controls.roleName.value;
    if (role && !this.registerForm.controls.department.value) {
      this.registerForm.patchValue({ department: role === 'FINANCE_HEAD' ? 'FINANCE' : role });
    }
  }

  onLogin(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.errorMsg.set('');
    this.successMsg.set('');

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

  onRegister(): void {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.errorMsg.set('');
    this.successMsg.set('');

    const payload = this.registerForm.getRawValue();
    this.auth.register(payload).subscribe({
      next: () => {
        this.loading.set(false);
        this.mode.set('login');
        this.loginForm.patchValue({ email: payload.email, password: '' });
        this.registerForm.reset();
        this.successMsg.set('Account created successfully. Please sign in.');
      },
      error: err => {
        this.loading.set(false);
        this.errorMsg.set(extractErrorMessage(err));
      }
    });
  }
}
