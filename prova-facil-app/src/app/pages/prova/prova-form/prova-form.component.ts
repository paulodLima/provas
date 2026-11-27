import {Component, DestroyRef, inject, OnDestroy, OnInit} from '@angular/core';
import {HttpErrorResponse} from '@angular/common/http';
import {takeUntilDestroyed} from '@angular/core/rxjs-interop';
import {Toast} from 'primeng/toast';
import {ConfirmDialog} from 'primeng/confirmdialog';
import {ConfirmationService, MessageService, PrimeTemplate} from 'primeng/api';
import {Panel} from 'primeng/panel';
import {FormBuilder, FormControl, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {NgIf} from '@angular/common';
import {ButtonDirective} from 'primeng/button';
import {Select} from 'primeng/select';
import {InputNumber} from 'primeng/inputnumber';
import {ProvaService} from '../prova.service';
import {DisciplinaResponse, ProvaRequest} from '../prova.interface';
import {DomSanitizer, SafeResourceUrl} from '@angular/platform-browser';
import {AssuntoResponse, SerieResponse} from '../../perguntas/perguntas.interface';
import {PerguntasService} from '../../perguntas/perguntas.service';
import {MultiSelect} from 'primeng/multiselect';
import {RouterLink} from '@angular/router';

@Component({
  selector: 'app-prova-form',
  imports: [
    Toast,
    ConfirmDialog,
    Panel,
    ReactiveFormsModule,
    ButtonDirective,
    NgIf,
    PrimeTemplate,
    Select,
    InputNumber,
    MultiSelect,
    RouterLink,
  ],
  providers: [ConfirmationService, MessageService],
  templateUrl: './prova-form.component.html',
  standalone: true,
  styleUrl: './prova-form.component.scss'
})
export class ProvaFormComponent implements OnInit, OnDestroy {
  private readonly destroyRef = inject(DestroyRef);
  private pdfObjectUrl?: string;
  form: FormGroup;
  pdfUrl?: SafeResourceUrl;
  versaoId: string | null = null;
  gerando = false;
  erroSorteio = '';
  seriesResponse: SerieResponse[] = [];
  disciplinas: DisciplinaResponse[] = [];
  assuntoResponse: AssuntoResponse[] = [];

  constructor(private fb: FormBuilder, private confirmationService: ConfirmationService, private messageService: MessageService, private provaService: ProvaService, private sanitizer: DomSanitizer, private perguntasService: PerguntasService) {
    this.form = this.fb.group({
      totalQuestoes: [null, [Validators.required, Validators.min(1)]],
      facil: [0, [Validators.required, Validators.min(0)]],
      medio: [0, [Validators.required, Validators.min(0)]],
      dificil: [0, [Validators.required, Validators.min(0)]],
      nota: [0, [Validators.required, Validators.min(0)]],
      serie: new FormControl<number | null>(null, Validators.required),
      disciplina: new FormControl<number | null>(null, Validators.required),
      assunto: new FormControl<number[] | null>([], Validators.required),
    });
  }

  ngOnInit(): void {
    this.getSeries()
    this.getDisciplina()
    //this.getAssunto()
  }

  get soma(): number {
    const {facil, medio, dificil} = this.form.value;
    return (facil || 0) + (medio || 0) + (dificil || 0);
  }

  get restante(): number {
    return (this.form.value.totalQuestoes || 0) - this.soma;
  }

  get valido(): boolean {
    return this.form.valid && this.restante === 0;
  }

  ngOnDestroy(): void {
    this.limparPdf();
  }

  gerarProvaPdf(): void {
    if (!this.valido || this.gerando) return;

    this.limparPdf();
    this.erroSorteio = '';
    this.gerando = true;
    const dados: ProvaRequest = this.form.value;
    this.provaService.gerarPdf(dados).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: response => {
        const blob = response.body;
        if (blob?.type === 'application/pdf') {
          this.pdfObjectUrl = URL.createObjectURL(blob);
          this.pdfUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.pdfObjectUrl);
          this.versaoId = response.headers.get('X-Prova-Versao');
        } else {
          this.erroSorteio = 'O servidor não retornou um PDF válido.';
        }
        this.gerando = false;
      },
      error: async (erro: HttpErrorResponse) => {
        this.erroSorteio = await this.mensagemErroSorteio(erro);
        this.gerando = false;
      }
    });
  }

  private limparPdf(): void {
    if (this.pdfObjectUrl) {
      URL.revokeObjectURL(this.pdfObjectUrl);
      this.pdfObjectUrl = undefined;
    }
    this.pdfUrl = undefined;
    this.versaoId = null;
  }

  private async mensagemErroSorteio(erro: HttpErrorResponse): Promise<string> {
    const mensagemPadrao = 'Não foi possível gerar a prova. Tente novamente.';
    try {
      const corpo = erro.error instanceof Blob ? JSON.parse(await erro.error.text()) : erro.error;
      return typeof corpo?.message === 'string' && corpo.message.trim() ? corpo.message : mensagemPadrao;
    } catch {
      return mensagemPadrao;
    }
  }
  private getAssunto() {
    this.perguntasService.getAssunto().subscribe({
      next: response => {
        this.assuntoResponse = response;
      },
      error: err => {
        console.log(err)
      }
    });
  }

  private getSeries() {
    this.perguntasService.getSeries().subscribe({
      next: response => {
        this.seriesResponse = response
      },
      error: err => {
        console.log(err)
      }
    });
  }
  private getDisciplina() {
    this.provaService.getDisciplina().subscribe({
      next: response => {
        this.disciplinas = response
      },
      error: err => {
        console.log(err)
      }
    });
  }

  onDisciplinaChange(disciplinaId: number): void {
    const disciplinaSelecionada = this.disciplinas.find(d => d.codigo === disciplinaId);
    this.assuntoResponse = disciplinaSelecionada ? disciplinaSelecionada.assuntos : [];
    this.form.patchValue({ assunto: [] });
  }

}
