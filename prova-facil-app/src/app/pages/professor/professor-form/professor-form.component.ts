import { Component, DestroyRef, inject, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ConfirmationService, MessageService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { ConfirmDialog } from 'primeng/confirmdialog';
import { Dialog } from 'primeng/dialog';
import { MultiSelect } from 'primeng/multiselect';
import { Panel } from 'primeng/panel';
import { TableModule } from 'primeng/table';
import { Tag } from 'primeng/tag';
import { Toast } from 'primeng/toast';
import { finalize, forkJoin } from 'rxjs';
import { Materia, Serie } from '../../auth/interface/login.interface';
import { LoginService } from '../../auth/service/login.service';
import { ProfessorGestao, VinculosProfessor } from '../professor.interface';
import { ProfessorService } from '../professor.service';

@Component({
  selector: 'app-professor-form',
  imports: [ButtonModule, ConfirmDialog, Dialog, FormsModule, MultiSelect, Panel, RouterLink, TableModule, Tag, Toast],
  providers: [ConfirmationService],
  templateUrl: './professor-form.component.html',
  styleUrl: './professor-form.component.scss'
})
export class ProfessorFormComponent implements OnInit {
  private readonly api = inject(ProfessorService);
  private readonly login = inject(LoginService);
  private readonly messages = inject(MessageService);
  private readonly confirmation = inject(ConfirmationService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly mostrarEscola = this.login.getRoles().includes('ADMIN');
  protected professores: ProfessorGestao[] = [];
  protected materias: Materia[] = [];
  protected series: Serie[] = [];
  protected carregando = false;
  protected carregandoEditor = false;
  protected salvando = false;
  protected erroLista = '';
  protected erroEdicao = '';
  protected editorAberto = false;
  protected professorSelecionado: ProfessorGestao | null = null;
  protected edicao: VinculosProfessor = { disciplinaIds: [], serieIds: [] };
  private catalogoCarregado = false;

  ngOnInit(): void {
    this.listar();
  }

  protected listar(): void {
    this.carregando = true;
    this.erroLista = '';
    this.api.listar().pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.carregando = false)
    ).subscribe({
      next: professores => this.professores = professores,
      error: erro => this.erroLista = this.mensagem(erro, 'Não foi possível carregar os professores.')
    });
  }

  protected abrirEdicao(professor: ProfessorGestao): void {
    if (this.catalogoCarregado) {
      this.preencherEdicao(professor);
      return;
    }
    this.carregandoEditor = true;
    forkJoin({ materias: this.login.getDisciplinas(), series: this.login.getSeries() }).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.carregandoEditor = false)
    ).subscribe({
      next: ({ materias, series }) => {
        this.materias = materias;
        this.series = series;
        this.catalogoCarregado = true;
        this.preencherEdicao(professor);
      },
      error: erro => this.notificarErro(erro, 'Não foi possível carregar as disciplinas e séries.')
    });
  }

  private preencherEdicao(professor: ProfessorGestao): void {
    this.professorSelecionado = professor;
    this.edicao = {
      disciplinaIds: professor.disciplinas.map(disciplina => disciplina.codigo),
      serieIds: professor.series.map(serie => serie.id)
    };
    this.erroEdicao = '';
    this.editorAberto = true;
  }

  protected salvarEdicao(): void {
    if (this.professorSelecionado === null || this.salvando) return;
    this.salvando = true;
    this.erroEdicao = '';
    this.api.editarVinculos(this.professorSelecionado.id, this.edicao).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.salvando = false)
    ).subscribe({
      next: () => {
        this.editorAberto = false;
        this.atualizado('Vínculos atualizados.');
      },
      error: erro => this.erroEdicao = this.mensagem(erro, 'Não foi possível salvar as alterações.')
    });
  }

  protected confirmarAcesso(professor: ProfessorGestao): void {
    const ativo = !professor.ativo;
    this.confirmation.confirm({
      header: ativo ? 'Reativar acesso' : 'Bloquear acesso',
      message: ativo
        ? `${professor.nome} poderá entrar no sistema novamente.`
        : `${professor.nome} perderá o acesso ao sistema, inclusive em sessões abertas.`,
      acceptLabel: ativo ? 'Reativar' : 'Bloquear',
      rejectLabel: 'Cancelar',
      accept: () => this.salvarAcesso(professor.id, ativo)
    });
  }

  private salvarAcesso(id: number, ativo: boolean): void {
    this.salvando = true;
    this.api.alterarAcesso(id, ativo).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.salvando = false)
    ).subscribe({
      next: () => this.atualizado(ativo ? 'Acesso reativado.' : 'Acesso bloqueado.'),
      error: erro => this.notificarErro(erro, 'Não foi possível alterar o acesso.')
    });
  }

  private atualizado(detail: string): void {
    this.messages.add({ severity: 'success', summary: 'Professores', detail });
    this.listar();
  }

  private notificarErro(erro: HttpErrorResponse, padrao: string): void {
    this.messages.add({ severity: 'error', summary: 'Professores', detail: this.mensagem(erro, padrao) });
  }

  private mensagem(erro: HttpErrorResponse, padrao: string): string {
    return typeof erro.error?.message === 'string' ? erro.error.message : padrao;
  }
}
