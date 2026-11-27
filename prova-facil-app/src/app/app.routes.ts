import { Router, Routes } from '@angular/router';
import { inject } from '@angular/core';
import { LoginService } from './pages/auth/service/login.service';
import {AppLayout} from './layout/component/app.layout';
import {AuthGuard} from './guards/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'auth/login', pathMatch: 'full' }
  ,{
    path: 'inicio',
    component: AppLayout,
    canActivate: [AuthGuard],
    children: [
      { path: '', pathMatch: 'full', loadComponent: () => import('./pages/inicio').then(m => m.Inicio) },
      { path: 'perguntas', loadChildren: () => import('./pages/perguntas/perguntas.module').then(m => m.PerguntasModule)},
      { path: 'serie', loadChildren: () => import('./pages/serie/serie.module').then(m => m.SerieModule)},
      { path: 'assunto', loadChildren: () => import('./pages/assunto/assunto.module').then(m => m.AssuntoModule)},
      { path: 'gabarito', loadChildren: () => import('./pages/gabarito/gabarito.module').then(m => m.GabaritoModule)},
      { path: 'prova', loadChildren: () => import('./pages/prova/prova.module').then(m => m.ProvaModule)},
      {
        path: 'professores',
        canActivate: [() => {
          const roles = inject(LoginService).getRoles();
          return roles.some(role => role === 'ADMIN' || role === 'ESCOLA')
            || inject(Router).createUrlTree(['/auth/access']);
        }],
        loadChildren: () => import('./pages/professor/professor.module').then(m => m.ProfessorModule)
      },
      { path: 'escola', loadChildren: () => import('./pages/escola/escola.module').then(m => m.EscolaModule)},
    ]
  },
  { path: 'auth', loadChildren: () => import('./pages/auth/auth.routes') },
];
