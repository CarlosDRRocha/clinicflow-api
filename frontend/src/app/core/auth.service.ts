import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginResponse, Me } from './models';

const TOKEN_KEY = 'clinicflow.token';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  readonly me = signal<Me | null>(null);

  get token(): string | null { return localStorage.getItem(TOKEN_KEY); }
  get autenticado(): boolean { return !!this.token; }
  get admin(): boolean { return this.me()?.role === 'ADMIN'; }

  async login(email: string, password: string): Promise<void> {
    const resp = await firstValueFrom(
      this.http.post<LoginResponse>(`${environment.apiUrl}/auth/login`, { email, password }));
    localStorage.setItem(TOKEN_KEY, resp.accessToken);
    await this.carregarMe();
  }

  async carregarMe(): Promise<Me | null> {
    if (!this.token) { this.me.set(null); return null; }
    try {
      const me = await firstValueFrom(this.http.get<Me>(`${environment.apiUrl}/auth/me`));
      this.me.set(me);
      return me;
    } catch {
      this.logout();
      return null;
    }
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    this.me.set(null);
  }
}
