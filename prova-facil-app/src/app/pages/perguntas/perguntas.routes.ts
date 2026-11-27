import {Routes} from "@angular/router";

export const perguntasRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./perguntas-list/perguntas-list.component').then((m) => m.PerguntasListComponent)
  },
  {
    path: 'novo',
    loadComponent: () => import('./perguntas-form/perguntas-form.component').then((m) => m.PerguntasFormComponent)
  },
  {
    path: 'textos-base',
    pathMatch: 'full',
    loadComponent: () => import('./textos-base/textos-base-list.component').then(m => m.TextosBaseListComponent)
  },
  {
    path: 'textos-base/novo',
    loadComponent: () => import('./textos-base/texto-base-form.component').then(m => m.TextoBaseFormComponent)
  },
  {
    path: 'textos-base/:id',
    loadComponent: () => import('./textos-base/texto-base-form.component').then(m => m.TextoBaseFormComponent)
  },
  {
    path: ':id',
    loadComponent: () => import('./perguntas-form/perguntas-form.component').then((m) => m.PerguntasFormComponent),
  }
];
