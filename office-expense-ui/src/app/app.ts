import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { NotificationService } from './services/api.service';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  private readonly router = inject(Router);
  readonly notify = inject(NotificationService);
  readonly auth = inject(AuthService);
  readonly sidebarOpen = signal(true);
  readonly isLoginRoute = signal(true);

  readonly showShell = computed(() => this.auth.isLoggedIn() && !this.isLoginRoute());
  readonly isFinanceHead = computed(() => this.auth.hasRole('FINANCE_HEAD'));
  readonly isEmployee = computed(() => this.auth.hasRole('EMPLOYEE'));
  readonly canViewEmployee = computed(() => this.auth.hasRole('EMPLOYEE', 'FINANCE_HEAD'));
  readonly canViewHr = computed(() => this.auth.hasRole('HR', 'FINANCE_HEAD'));
  readonly canViewAdmin = computed(() => this.auth.hasRole('ADMIN', 'FINANCE_HEAD'));

  constructor() {
    this.isLoginRoute.set(this.router.url.startsWith('/login'));
    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe(e => this.isLoginRoute.set(e.urlAfterRedirects.startsWith('/login')));
  }

  toggleSidebar(): void {
    this.sidebarOpen.update(v => !v);
  }

  logout(): void {
    this.notify.clear();
    this.auth.logout(true);
  }
}
