import {Routes} from "@angular/router";

export const provaRoutes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./prova-form/prova-form.component').then((m) => m.ProvaFormComponent)
  },
  {
    path: 'historico',
    loadComponent: () => import('./prova-historico/prova-historico.component').then(m => m.ProvaHistoricoComponent)
  },
  {
    path: 'historico/:id',
    loadComponent: () => import('./prova-historico/prova-historico.component').then(m => m.ProvaHistoricoComponent)
  }
];
