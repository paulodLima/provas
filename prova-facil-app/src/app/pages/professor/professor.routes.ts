import {Routes} from "@angular/router";

export const professorRoutes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./professor-form/professor-form.component').then((m) => m.ProfessorFormComponent)
  },
  {
    path: 'novo',
    loadComponent: () => import('../auth/criar-conta').then(m => m.CriarConta)
  }
];
