import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { mensagemErro } from '../core/api.service';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-login', standalone: true, imports: [FormsModule],
  template: `
    <main class="auth-main"><section class="auth-card">
      <h1>ClinicFlow</h1>
      <p class="muted">Agenda da clinica. Entre com seu e-mail e senha.</p>
      <form (ngSubmit)="entrar()" class="grid">
        <label>E-mail <input type="email" [(ngModel)]="email" name="email" required autocomplete="email"></label>
        <label>Senha <input type="password" [(ngModel)]="senha" name="senha" required autocomplete="current-password"></label>
        @if (erro()) { <p class="erro">{{ erro() }}</p> }
        <button type="submit" [disabled]="carregando()">{{ carregando() ? 'Entrando...' : 'Entrar' }}</button>
      </form>
      <p class="muted">Ambiente local: use as credenciais demo do seed (veja o README da API).</p>
    </section></main>`,
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  email = ''; senha = '';
  erro = signal(''); carregando = signal(false);

  async entrar(): Promise<void> {
    this.carregando.set(true); this.erro.set('');
    try {
      await this.auth.login(this.email.trim(), this.senha);
      await this.router.navigateByUrl('/agenda');
    } catch (e) {
      this.erro.set(mensagemErro(e, 'Nao foi possivel entrar. Confira e-mail e senha.'));
    } finally { this.carregando.set(false); }
  }
}
