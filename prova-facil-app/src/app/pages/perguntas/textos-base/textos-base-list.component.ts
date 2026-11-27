import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { Panel } from 'primeng/panel';
import { TableModule } from 'primeng/table';
import { PerguntasService } from '../perguntas.service';
import { TextoBaseResumo } from '../perguntas.interface';

@Component({
  standalone: true,
  selector: 'app-textos-base-list',
  imports: [RouterLink, ButtonDirective, Panel, TableModule],
  template: `
    <header class="pf-page-head">
      <div>
        <h1 class="pf-title">Textos-base</h1>
        <p>Organize questões que usam o mesmo texto.</p>
      </div>
      <div class="pf-actions">
        <a pButton routerLink="/inicio/perguntas" class="p-button-outlined">Banco de questões</a>
        <a pButton routerLink="novo"><i class="pi pi-plus" aria-hidden="true"></i> Novo texto-base</a>
      </div>
    </header>

    <p-panel class="pf-panel">
      @if (erro()) {
        <p role="alert">Não foi possível carregar seus textos-base.</p>
        <button pButton type="button" class="p-button-outlined" (click)="carregar()">Tentar novamente</button>
      } @else {
        <p-table [value]="textos()" [loading]="carregando()" class="pf-table" [paginator]="textos().length > 10" [rows]="10">
          <ng-template #header>
            <tr><th>Título</th><th>Questões</th><th>Ações</th></tr>
          </ng-template>
          <ng-template #body let-texto>
            <tr>
              <td>{{ texto.titulo }}</td>
              <td>{{ texto.totalQuestoes }}</td>
              <td><a pButton [routerLink]="[texto.id]" class="p-button-outlined p-button-sm">Editar</a></td>
            </tr>
          </ng-template>
          <ng-template #emptymessage>
            @if (!carregando()) {
              <tr><td colspan="3" class="pf-empty">Você ainda não cadastrou um texto-base.</td></tr>
            }
          </ng-template>
        </p-table>
      }
    </p-panel>
  `
})
export class TextosBaseListComponent {
  private readonly perguntas = inject(PerguntasService);
  readonly textos = signal<TextoBaseResumo[]>([]);
  readonly carregando = signal(false);
  readonly erro = signal(false);

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.erro.set(false);
    this.carregando.set(true);
    this.perguntas.listarTextosBase().subscribe({
      next: textos => {
        this.textos.set(textos);
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set(true);
        this.carregando.set(false);
      }
    });
  }
}
