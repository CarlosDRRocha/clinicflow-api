export function hora(iso: string): string {
  return new Date(iso).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
}
export function dataHora(iso: string): string {
  return new Date(iso).toLocaleString('pt-BR', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
  });
}
export function statusLabel(status: string): string {
  return { SCHEDULED: 'Agendado', CANCELLED: 'Cancelado', COMPLETED: 'Concluido' }[status] ?? status;
}
/** Intervalo [inicio, fim) do dia local em ISO, para filtrar a agenda. */
export function intervaloDoDia(dia: Date): { from: string; to: string } {
  const inicio = new Date(dia.getFullYear(), dia.getMonth(), dia.getDate());
  const fim = new Date(inicio); fim.setDate(fim.getDate() + 1);
  return { from: inicio.toISOString(), to: fim.toISOString() };
}
/** Monta startsAt/endsAt ISO a partir de data (yyyy-MM-dd), hora (HH:mm) e duracao em minutos. */
export function montarHorario(data: string, horaInicio: string, duracaoMin: number): { startsAt: string; endsAt: string } {
  const inicio = new Date(`${data}T${horaInicio}:00`);
  const fim = new Date(inicio.getTime() + duracaoMin * 60000);
  return { startsAt: inicio.toISOString(), endsAt: fim.toISOString() };
}
export function hojeISO(): string {
  const d = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}
