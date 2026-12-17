import { Component, inject, Input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, mensagemErro } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ToastService } from '../core/toast.service';

interface Pessoa { id: string; fullName: string; email: string | null; extra: string; }

/** Lista + cadastro de profissionais ou pacientes (mesma forma, campos diferentes). */
@Component({
  selector: 'app-pessoas', standalone: true, imports: [FormsModule],
  template: `
    <div class="page-head"><div><h1>{{ titulo }}</h1><p class="muted">{{ pessoas().length }} cadastrado(s)</p></div></div>
    @if (podeEditar()) {
      <section class="card"><h2>{{ editando() ? 'Editar' : 'Novo cadastro' }}</h2>
        <form (ngSubmit)="salvar()" class="grid form">
          <label>Nome completo <input [(ngModel)]="form.fullName" name="nome" required maxlength="160"></label>
          <label>{{ rotuloExtra }} <input [(ngModel)]="form.extra" name="extra" [required]="tipo === 'profissionais'" maxlength="120"></label>
          <label>E-mail <input type="email" [(ngModel)]="form.email" name="email"></label>
          <button type="submit" [disabled]="salvando()">{{ salvando() ? 'Salvando...' : 'Salvar' }}</button>
          @if (editando()) { <button type="button" class="ghost" (click)="cancelarEdicao()">Cancelar edicao</button> }
        </form></section>
    } @else { <p class="muted">Seu perfil pode consultar, mas nao cadastrar profissionais.</p> }
    <section class="card">
      @if (carregando()) { <p class="muted">Carregando...</p> }
      @else if (!pessoas().length) { <p class="muted">Nenhum cadastro ainda.</p> }
      @else { <table><thead><tr><th>Nome</th><th>{{ rotuloExtra }}</th><th>E-mail</th><th></th></tr></thead>
        <tbody>@for (p of pessoas(); track p.id) {
          <tr><td>{{ p.fullName }}</td><td>{{ p.extra }}</td><td>{{ p.email ?? '—' }}</td>
          <td>@if (podeEditar()) { <button type="button" class="ghost" (click)="editar(p)">Editar</button> }</td></tr>
        }</tbody></table> }
    </section>`,
})
export class PessoasComponent implements OnInit {
  @Input({ required: true }) tipo!: 'profissionais' | 'pacientes';
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private toast = inject(ToastService);
  pessoas = signal<Pessoa[]>([]);
  carregando = signal(false); salvando = signal(false); editando = signal<string | null>(null);
  form = { fullName: '', extra: '', email: '' };

  get titulo(): string { return this.tipo === 'profissionais' ? 'Profissionais' : 'Pacientes'; }
  get rotuloExtra(): string { return this.tipo === 'profissionais' ? 'Especialidade' : 'Telefone'; }
  podeEditar(): boolean { return this.tipo === 'pacientes' || this.auth.admin; }

  async ngOnInit(): Promise<void> { await this.carregar(); }

  async carregar(): Promise<void> {
    this.carregando.set(true);
    try {
      if (this.tipo === 'profissionais') {
        const page = await this.api.profissionais();
        this.pessoas.set(page.content.map(p => ({ id: p.id, fullName: p.fullName, email: p.email, extra: p.specialty })));
      } else {
        const page = await this.api.pacientes();
        this.pessoas.set(page.content.map(p => ({ id: p.id, fullName: p.fullName, email: p.email, extra: p.phone ?? '—' })));
      }
    } catch (e) { this.toast.error(mensagemErro(e)); }
    finally { this.carregando.set(false); }
  }

  editar(p: Pessoa): void {
    this.editando.set(p.id);
    this.form = { fullName: p.fullName, extra: p.extra === '—' ? '' : p.extra, email: p.email ?? '' };
  }
  cancelarEdicao(): void { this.editando.set(null); this.form = { fullName: '', extra: '', email: '' }; }

  async salvar(): Promise<void> {
    this.salvando.set(true);
    try {
      const id = this.editando();
      if (this.tipo === 'profissionais') {
        const body = { fullName: this.form.fullName.trim(), specialty: this.form.extra.trim(), email: this.form.email || undefined };
        if (id) await this.api.atualizarProfissional(id, body); else await this.api.criarProfissional(body);
      } else {
        const body = { fullName: this.form.fullName.trim(), phone: this.form.extra || undefined, email: this.form.email || undefined };
        if (id) await this.api.atualizarPaciente(id, body); else await this.api.criarPaciente(body);
      }
      this.toast.success('Cadastro salvo.');
      this.cancelarEdicao();
      await this.carregar();
    } catch (e) { this.toast.error(mensagemErro(e)); }
    finally { this.salvando.set(false); }
  }
}
