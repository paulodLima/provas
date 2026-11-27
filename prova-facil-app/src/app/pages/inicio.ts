import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LoginService } from './auth/service/login.service';
import { StorageService } from '../guards/storage.service';

@Component({
  selector: 'app-inicio',
  standalone: true,
  imports: [RouterLink],
  template: `
    <header class="pf-home-welcome">
      <div>
        <h1 class="pf-title">{{ primeiroNome ? 'Olá, ' + primeiroNome : 'Início' }}</h1>
        @if (podeCriarProvas) {
          <p>Organize suas questões e prepare as próximas avaliações.</p>
        } @else {
          <p>Acesse os dados da escola e os cadastros disponíveis.</p>
        }
      </div>
      @if (podeCriarProvas) {
        <a class="pf-welcome-action" routerLink="prova"><i class="pi pi-file" aria-hidden="true"></i> Gerar prova</a>
      }
    </header>
    <section class="pf-home-section" aria-labelledby="atalhos-inicio">
      <h2 id="atalhos-inicio">Acesso rápido</h2>
      <nav class="pf-home-links" aria-label="Atalhos">
      @if (podeCriarProvas) {
        <a routerLink="perguntas"><i class="pi pi-list" aria-hidden="true"></i>Banco de questões</a>
        <a routerLink="perguntas/novo"><i class="pi pi-plus" aria-hidden="true"></i>Nova questão</a>
        <a routerLink="serie"><i class="pi pi-graduation-cap" aria-hidden="true"></i>Séries</a>
        <a routerLink="assunto"><i class="pi pi-book" aria-hidden="true"></i>Assuntos</a>
      }
      @if (podeConsultarEscola && usuarioId) {
        <a [routerLink]="['escola', usuarioId]"><i class="pi pi-building" aria-hidden="true"></i>Dados da escola</a>
      }
      @if (podeConsultarEscola) {
        <a routerLink="escola"><i class="pi pi-plus" aria-hidden="true"></i>Cadastrar escola</a>
      }
      </nav>
    </section>
  `
})
export class Inicio {
  private readonly roles = inject(LoginService).getRoles();
  readonly podeCriarProvas = this.roles.includes('USER') || this.roles.includes('ADMIN');
  readonly podeConsultarEscola = this.roles.includes('ESCOLA') || this.roles.includes('ADMIN');
  readonly usuarioId = inject(StorageService).getItem('user_id');
  readonly primeiroNome = inject(LoginService).getUsuarioLogado().trim().split(/\s+/, 1)[0];
}
