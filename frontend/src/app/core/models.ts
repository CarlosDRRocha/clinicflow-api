export interface LoginResponse { accessToken: string; tokenType: string; expiresInSeconds: number; }
export interface Me { userId: string; tenantId: string; email: string; role: 'ADMIN' | 'RECEPTIONIST'; }
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }
export interface Professional { id: string; fullName: string; specialty: string; email: string | null; createdAt: string; }
export interface Patient { id: string; fullName: string; email: string | null; phone: string | null; createdAt: string; }
export type AppointmentStatus = 'SCHEDULED' | 'CANCELLED' | 'COMPLETED';
export interface Appointment {
  id: string; professionalId: string; patientId: string;
  startsAt: string; endsAt: string; status: AppointmentStatus;
  notes: string | null; createdAt: string;
}
export interface CreateAppointment {
  professionalId: string; patientId: string; startsAt: string; endsAt: string; notes?: string;
}
