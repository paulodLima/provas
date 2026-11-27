import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AppAuthLayout } from '../../layout/component/app.auth-layout';

@Component({
  selector: 'app-auth-access',
  standalone: true,
  imports: [RouterLink, ButtonModule, AppAuthLayout],
  template: `
    <app-auth-layout title="Acesso restrito" description="Sua conta não tem permissão para abrir esta página.">
      <a pButton routerLink="/" label="Voltar ao início"></a>
    </app-auth-layout>
  `
})
export class Access {}
