import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { ThemeService } from './core/theme.service';
import { ToastComponent } from './shared/toast.component';

@Component({
  selector: 'app-root', standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ToastComponent],
  template: `
    @if (auth.autenticado) {
      <div class="shell">
        <aside>
          <a class="brand" routerLink="/agenda">ClinicFlow</a>
          <nav>
            <a routerLink="/agenda" routerLinkActive="ativo">Agenda</a>
            <a routerLink="/profissionais" routerLinkActive="ativo">Profissionais</a>
            <a routerLink="/pacientes" routerLinkActive="ativo">Pacientes</a>
          </nav>
          <div class="user-box">
            <span>{{ auth.me()?.email }}</span>
            <span>{{ auth.me()?.role === 'ADMIN' ? 'Administrador' : 'Recepcao' }}</span>
            <button type="button" class="ghost" (click)="tema.toggle()">
              Tema {{ tema.theme() === 'dark' ? 'claro' : 'escuro' }}</button>
            <button type="button" class="ghost" (click)="sair()">Sair</button>
          </div>
        </aside>
        <main><router-outlet /></main>
      </div>
    } @else { <router-outlet /> }
    <app-toasts />`,
})
export class App {
  auth = inject(AuthService);
  tema = inject(ThemeService);
  private router = inject(Router);
  constructor() { this.tema.init(); }

  async sair(): Promise<void> {
    this.auth.logout();
    await this.router.navigateByUrl('/login');
  }
}
