import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { Appointment, CreateAppointment, Page, Patient, Professional } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private base = environment.apiUrl;

  profissionais(): Promise<Page<Professional>> {
    return firstValueFrom(this.http.get<Page<Professional>>(`${this.base}/professionals`,
      { params: new HttpParams().set('size', 100) }));
  }
  criarProfissional(body: { fullName: string; specialty: string; email?: string }): Promise<Professional> {
    return firstValueFrom(this.http.post<Professional>(`${this.base}/professionals`, body));
  }
  atualizarProfissional(id: string, body: { fullName: string; specialty: string; email?: string }): Promise<Professional> {
    return firstValueFrom(this.http.put<Professional>(`${this.base}/professionals/${id}`, body));
  }

  pacientes(): Promise<Page<Patient>> {
    return firstValueFrom(this.http.get<Page<Patient>>(`${this.base}/patients`,
      { params: new HttpParams().set('size', 100) }));
  }
  criarPaciente(body: { fullName: string; email?: string; phone?: string }): Promise<Patient> {
    return firstValueFrom(this.http.post<Patient>(`${this.base}/patients`, body));
  }
  atualizarPaciente(id: string, body: { fullName: string; email?: string; phone?: string }): Promise<Patient> {
    return firstValueFrom(this.http.put<Patient>(`${this.base}/patients/${id}`, body));
  }

  agendamentos(filtros: { from?: string; to?: string; professionalId?: string; status?: string }): Promise<Page<Appointment>> {
    let params = new HttpParams().set('size', 100);
    for (const [k, v] of Object.entries(filtros)) if (v) params = params.set(k, v);
    return firstValueFrom(this.http.get<Page<Appointment>>(`${this.base}/appointments`, { params }));
  }
  criarAgendamento(body: CreateAppointment): Promise<Appointment> {
    return firstValueFrom(this.http.post<Appointment>(`${this.base}/appointments`, body));
  }
  cancelarAgendamento(id: string): Promise<Appointment> {
    return firstValueFrom(this.http.patch<Appointment>(`${this.base}/appointments/${id}/cancel`, {}));
  }
}

/** Extrai a mensagem de um erro RFC 7807 (problem+json) da API. */
export function mensagemErro(e: unknown, padrao = 'Algo deu errado. Tente de novo.'): string {
  const err = e as { status?: number; error?: { detail?: string; fieldErrors?: Record<string, string> } };
  if (err?.status === 409) return err.error?.detail ?? 'Conflito de horario: ja existe agendamento nesse periodo.';
  if (err?.error?.fieldErrors) return Object.values(err.error.fieldErrors).join(' ');
  return err?.error?.detail ?? padrao;
}
