import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { ApiService, mensagemErro } from './api.service';

describe('ApiService', () => {
  it('busca agendamentos com filtros', async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const api = TestBed.inject(ApiService);
    const http = TestBed.inject(HttpTestingController);
    const promise = api.agendamentos({ from: '2026-12-17T00:00:00Z', to: '2026-12-18T00:00:00Z', status: 'SCHEDULED' });
    const req = http.expectOne(r => r.url.endsWith('/appointments'));
    expect(req.request.params.get('status')).toBe('SCHEDULED');
    req.flush({ content: [], page: 0, size: 100, totalElements: 0, totalPages: 0 });
    await expect(promise).resolves.toMatchObject({ totalElements: 0 });
    http.verify();
  });

  it('mensagem de conflito 409', () => {
    expect(mensagemErro({ status: 409, error: {} })).toContain('Conflito');
    expect(mensagemErro({ error: { detail: 'detalhe' } })).toBe('detalhe');
  });
});
