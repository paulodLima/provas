import {Panel} from 'primeng/panel';
import {Component} from '@angular/core';
import {Router} from '@angular/router';
import {ButtonModule} from 'primeng/button';
import {InputText} from 'primeng/inputtext';
import {FormsModule} from '@angular/forms';
import {LoginService} from './service/login.service';
import {Escola, Materia, PostProfessorRequest, Serie} from './interface/login.interface';
import {Toast} from 'primeng/toast';
import {MessageService} from 'primeng/api';
import {NgIf} from '@angular/common';
import {DropdownModule} from 'primeng/dropdown';
import {MultiSelect} from 'primeng/multiselect';

@Component({
  selector: 'app-cadastrar-professor',
  standalone: true,
  imports: [Panel, ButtonModule, InputText, FormsModule, Toast, NgIf, DropdownModule, MultiSelect],
  template: `
    <p-toast />
    <header class="pf-page-head">
      <div><h1 class="pf-title">Cadastrar professor</h1><p>Selecione a escola, as disciplinas e as séries.</p></div>
    </header>
    <p-panel class="pf-panel">
      <form class="pf-form" #professorForm="ngForm" (ngSubmit)="cadastrar()">
        <div class="pf-grid">
          <div class="pf-field">
            <label for="professor-nome">Nome completo</label>
            <input pInputText id="professor-nome" name="nome" autocomplete="name" [(ngModel)]="nome" #nomeModel="ngModel" required />
            <span *ngIf="nomeModel.invalid && nomeModel.touched" class="text-red-700 text-sm">Informe seu nome.</span>
          </div>
          <div class="pf-field">
            <label for="professor-email">E-mail</label>
            <input pInputText type="email" id="professor-email" name="email" autocomplete="email" [(ngModel)]="email"
                   #emailModel="ngModel" required email />
            <span *ngIf="emailModel.invalid && emailModel.touched" class="text-red-700 text-sm">Informe um e-mail válido.</span>
          </div>
        </div>
        <div class="pf-field">
          <label for="professor-escola">Escola</label>
          <p-dropdown inputId="professor-escola" name="escola" [options]="escolas" [(ngModel)]="escolaSelecionada"
                      optionLabel="nome" optionValue="id" placeholder="Selecione sua escola" [filter]="true"
                      #escolaModel="ngModel" required />
          <span *ngIf="escolaModel.invalid && escolaModel.touched" class="text-red-700 text-sm">Selecione uma escola.</span>
        </div>
        <div class="pf-grid">
          <div class="pf-field">
            <label for="professor-disciplina">Disciplinas</label>
            <p-multiselect inputId="professor-disciplina" name="materia" [options]="materias" [(ngModel)]="materiaSelecionada"
                           optionLabel="descricao" optionValue="codigo" placeholder="Selecione as disciplinas"
                           [filter]="true" #materiaModel="ngModel" required />
            <span *ngIf="materiaModel.invalid && materiaModel.touched" class="text-red-700 text-sm">Selecione pelo menos uma disciplina.</span>
          </div>
          <div class="pf-field">
            <label for="professor-serie">Séries</label>
            <p-multiselect inputId="professor-serie" name="serie" [options]="series" [(ngModel)]="serieSelecionada"
                           optionLabel="nome" optionValue="id" placeholder="Selecione as séries" [filter]="true"
                           #serieModel="ngModel" required />
            <span *ngIf="serieModel.invalid && serieModel.touched" class="text-red-700 text-sm">Selecione pelo menos uma série.</span>
          </div>
        </div>
        <div class="pf-actions">
          <p-button label="Cadastrar professor" type="submit" [disabled]="professorForm.invalid || !podeCadastrar" />
          <p-button label="Cancelar" severity="secondary" [outlined]="true" (onClick)="Cancelar()" />
        </div>
      </form>
    </p-panel>
  `
})

export class CriarConta{
  email: string = '';
  nome: string = '';
  senha: string = 'provisorio';
  confirmarSenha: string = '';
  senhasNaoConferem: boolean = false;
  senhaInvalida: boolean = false;
  materias: Materia[] = [];
  materiaSelecionada: number[] = [];
  series: Serie[] = [];
  serieSelecionada: number[] = [];
  escolas: Escola[] = [];
  escolaSelecionada: number | null = null;

  constructor(private loginService: LoginService, private messageService: MessageService, private router: Router) {
    this.loginService.getDisciplinas().subscribe(value => {
      this.materias = value;
    }, error => {
      console.log(error)
    })

    this.loginService.getSeries().subscribe(value => {
      this.series = value;
    }, error => {
      console.log(error)
    })

    this.loginService.getEscolas().subscribe(value => {
      this.escolas = value;
      this.escolas = [
        { id: -1, nome: '➕ Nova Escola' },
        ...this.escolas
      ];
    }, error => {
      console.log(error)
    })
  }

  get podeCadastrar(): boolean {
    return Boolean(this.email.trim() && this.nome.trim() && this.materiaSelecionada?.length
      && this.serieSelecionada?.length && this.escolaSelecionada && this.escolaSelecionada > 0);
  }

  cadastrar(): void {
    if (!this.podeCadastrar) {
      return;
    }
    const request: PostProfessorRequest = {
      email: this.email,
      nome: this.nome,
      senha: this.senha,
      disciplina: this.materiaSelecionada,
      serie: this.serieSelecionada,
      escola: String(this.escolaSelecionada),
      tipo: 'PROFESSOR'
    };
    this.loginService.cadastrarProfessorLogin(request).subscribe({
      next: response => {
        this.messageService.add({severity: 'success', summary: 'Sucesso', detail: 'Cadastro Realizado com Sucesso!'});
        setTimeout(() => {
          this.router.navigate(['/inicio/professores']);
        }, 1000);
      },
      error: err => {
        const erros = err.error.erros;

        const erroDetalhado = Array.isArray(erros)
          ? erros.map((e: any) => e.message || JSON.stringify(e)).join('\n')
          : typeof erros === 'string'
            ? erros
            : 'Erro desconhecido.';

        this.messageService.add({
          severity: 'error',
          summary: 'Erro',
          detail: erroDetalhado
        });
      }
    });
  }

  Cancelar() {
    this.router.navigate(['/inicio/professores']);
  }

  validarSenhas() {
    this.senhasNaoConferem = this.senha !== this.confirmarSenha;
    this.senhaInvalida = !this.senha || this.senha.trim() === '';
  }

}
