import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./features/login.component').then(m => m.LoginComponent) },
  { path: 'agenda', canActivate: [authGuard],
    loadComponent: () => import('./features/agenda.component').then(m => m.AgendaComponent) },
  { path: 'profissionais', canActivate: [authGuard],
    loadComponent: () => import('./features/pessoas.component').then(m => m.PessoasComponent),
    data: { tipo: 'profissionais' } },
  { path: 'pacientes', canActivate: [authGuard],
    loadComponent: () => import('./features/pessoas.component').then(m => m.PessoasComponent),
    data: { tipo: 'pacientes' } },
  { path: '', pathMatch: 'full', redirectTo: 'agenda' },
  { path: '**', redirectTo: 'agenda' },
];
