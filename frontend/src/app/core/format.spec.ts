import { describe, expect, it } from 'vitest';
import { intervaloDoDia, montarHorario, statusLabel } from './format';

describe('format', () => {
  it('traduz status', () => {
    expect(statusLabel('SCHEDULED')).toBe('Agendado');
    expect(statusLabel('CANCELLED')).toBe('Cancelado');
    expect(statusLabel('COMPLETED')).toBe('Concluido');
  });
  it('intervalo do dia cobre 24h', () => {
    const { from, to } = intervaloDoDia(new Date(2026, 11, 17, 15, 30));
    expect(new Date(to).getTime() - new Date(from).getTime()).toBe(24 * 3600 * 1000);
  });
  it('monta horario com duracao', () => {
    const { startsAt, endsAt } = montarHorario('2026-12-18', '09:00', 45);
    expect(new Date(endsAt).getTime() - new Date(startsAt).getTime()).toBe(45 * 60000);
  });
});
