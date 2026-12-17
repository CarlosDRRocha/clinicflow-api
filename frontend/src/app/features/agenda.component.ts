import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, mensagemErro } from '../core/api.service';
import { dataHora, hojeISO, hora, intervaloDoDia, montarHorario, statusLabel } from '../core/format';
import { Appointment, Patient, Professional } from '../core/models';
import { ToastService } from '../core/toast.service';

@Component({
  selector: 'app-agenda', standalone: true, imports: [FormsModule],
  template: `
    <div class="page-head"><div><h1>Agenda</h1><p class="muted">{{ agendamentos().length }} agendamento(s) no dia</p></div>
      <label>Dia <input type="date" [(ngModel)]="dia" (ngModelChange)="carregar()"></label></div>

    <section class="card"><h2>Novo agendamento</h2>
      <form (ngSubmit)="criar()" class="grid form">
        <label>Profissional <select [(ngModel)]="form.professionalId" name="prof" required>
          <option value="" disabled>Selecione</option>
          @for (p of profissionais(); track p.id) { <option [value]="p.id">{{ p.fullName }} — {{ p.specialty }}</option> }
        </select></label>
        <label>Paciente <select [(ngModel)]="form.patientId" name="pac" required>
          <option value="" disabled>Selecione</option>
          @for (p of pacientes(); track p.id) { <option [value]="p.id">{{ p.fullName }}</option> }
        </select></label>
        <label>Data <input type="date" [(ngModel)]="form.data" name="data" required></label>
        <label>Hora <input type="time" [(ngModel)]="form.hora" name="hora" required></label>
        <label>Duracao (min) <input type="number" [(ngModel)]="form.duracao" name="dur" min="5" step="5" required></label>
        <label>Observacoes <input [(ngModel)]="form.notes" name="notes" maxlength="500"></label>
        <button type="submit" [disabled]="salvando()">{{ salvando() ? 'Agendando...' : 'Agendar' }}</button>
      </form>
      <p class="muted">A API nao expoe horarios livres: conflitos retornam 409 e sao mostrados aqui.</p>
    </section>

    <section class="card"><h2>Agendamentos do dia</h2>
      @if (carregando()) { <p class="muted">Carregando...</p> }
      @else if (!agendamentos().length) { <p class="muted">Nenhum agendamento neste dia.</p> }
      @else {
        <table><thead><tr><th>Hora</th><th>Paciente</th><th>Profissional</th><th>Status</th><th></th></tr></thead>
        <tbody>@for (a of agendamentos(); track a.id) {
          <tr><td>{{ hora(a.startsAt) }}–{{ hora(a.endsAt) }}</td>
          <td>{{ nomePaciente(a.patientId) }}</td><td>{{ nomeProfissional(a.professionalId) }}</td>
          <td>{{ statusLabel(a.status) }}</td>
          <td>@if (a.status === 'SCHEDULED') { <button type="button" class="ghost" (click)="cancelar(a)">Cancelar</button> }</td></tr>
        }</tbody></table>
      }
    </section>`,
})
export class AgendaComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  dia = hojeISO();
  agendamentos = signal<Appointment[]>([]);
  profissionais = signal<Professional[]>([]);
  pacientes = signal<Patient[]>([]);
  carregando = signal(false); salvando = signal(false);
  form = { professionalId: '', patientId: '', data: hojeISO(), hora: '09:00', duracao: 30, notes: '' };
  hora = hora; dataHora = dataHora; statusLabel = statusLabel;

  async ngOnInit(): Promise<void> {
    try {
      const [profs, pacs] = await Promise.all([this.api.profissionais(), this.api.pacientes()]);
      this.profissionais.set(profs.content); this.pacientes.set(pacs.content);
    } catch (e) { this.toast.error(mensagemErro(e)); }
    await this.carregar();
  }

  async carregar(): Promise<void> {
    this.carregando.set(true);
    try {
      const { from, to } = intervaloDoDia(new Date(`${this.dia}T12:00:00`));
      const page = await this.api.agendamentos({ from, to });
      this.agendamentos.set([...page.content].sort((a, b) => a.startsAt.localeCompare(b.startsAt)));
    } catch (e) { this.toast.error(mensagemErro(e)); }
    finally { this.carregando.set(false); }
  }

  async criar(): Promise<void> {
    this.salvando.set(true);
    try {
      const { startsAt, endsAt } = montarHorario(this.form.data, this.form.hora, Number(this.form.duracao));
      await this.api.criarAgendamento({
        professionalId: this.form.professionalId, patientId: this.form.patientId,
        startsAt, endsAt, notes: this.form.notes || undefined,
      });
      this.toast.success('Agendamento criado.');
      this.dia = this.form.data;
      await this.carregar();
    } catch (e) { this.toast.error(mensagemErro(e)); }
    finally { this.salvando.set(false); }
  }

  async cancelar(a: Appointment): Promise<void> {
    try {
      await this.api.cancelarAgendamento(a.id);
      this.toast.success('Agendamento cancelado.');
      await this.carregar();
    } catch (e) { this.toast.error(mensagemErro(e)); }
  }

  nomePaciente(id: string): string { return this.pacientes().find(p => p.id === id)?.fullName ?? 'Paciente'; }
  nomeProfissional(id: string): string { return this.profissionais().find(p => p.id === id)?.fullName ?? 'Profissional'; }
}
