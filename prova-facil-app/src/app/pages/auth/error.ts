import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AppAuthLayout } from '../../layout/component/app.auth-layout';

@Component({
  selector: 'app-auth-error',
  standalone: true,
  imports: [RouterLink, ButtonModule, AppAuthLayout],
  template: `
    <app-auth-layout title="Não foi possível abrir a página" description="Volte para o início e tente novamente.">
      <a pButton routerLink="/" label="Voltar ao início"></a>
    </app-auth-layout>
  `
})
export class Error {}
