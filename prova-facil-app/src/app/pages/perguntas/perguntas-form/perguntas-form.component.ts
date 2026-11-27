import {Component, OnInit} from '@angular/core';
import {InputText} from 'primeng/inputtext';
import {Select} from 'primeng/select';
import {FormArray, FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators} from '@angular/forms';
import {Textarea} from 'primeng/textarea';
import {DropdownModule} from 'primeng/dropdown';
import {Button, ButtonDirective} from 'primeng/button';
import {Panel} from 'primeng/panel';
import {DatePipe, NgForOf, NgIf, NgOptimizedImage} from '@angular/common';
import {PerguntasService} from '../perguntas.service';
import {
  AlternativaErradaResponse, ArquivoRequest,
  AssuntoResponse, DetalheArquivo,
  PerguntasResponse, PostPerguntaRequest,
  SerieResponse
} from '../perguntas.interface';
import {SelectButton} from 'primeng/selectbutton';
import {ActivatedRoute, Router} from '@angular/router';
import {ConfirmationService, MessageService} from 'primeng/api';
import {Toast} from 'primeng/toast';
import {Dialog} from 'primeng/dialog';
import {DisciplinaResponse} from '../../prova/prova.interface';
import {ProvaService} from '../../prova/prova.service';
import {TableModule} from 'primeng/table';
import {Tooltip} from 'primeng/tooltip';

@Component({
  selector: 'app-perguntas-form',
  imports: [
    Select,
    FormsModule,
    DropdownModule,
    Button,
    Panel,
    InputText,
    SelectButton,
    Textarea,
    ButtonDirective,
    NgForOf,
    ReactiveFormsModule,
    NgIf,
    Toast,
    Dialog,
    TableModule,
    DatePipe,
    Tooltip,
  ],
  providers: [MessageService, ConfirmationService],
  templateUrl: './perguntas-form.component.html',
  standalone: true,
  styleUrl: './perguntas-form.component.scss'
})
export class PerguntasFormComponent implements OnInit {
  seriesResponse: SerieResponse[] = [];
  assuntoResponse: AssuntoResponse[] = [];
  disciplinas: DisciplinaResponse[] = [];
  stateOptions: any[] = [{label: 'Múltipla escolha', value: 1}, {label: 'Dissertativa', value: 2}];
  respostasIncorretas: AlternativaErradaResponse[] = [];
  respostasIniciais: AlternativaErradaResponse[] = [];
  dificuldades: any[] = [{label: 'Fácil', value: 'FACIL'}, {label: 'Médio', value: 'MEDIO'}, {
    label: 'Difícil',
    value: 'DIFICIL'
  }];
  editando = false;
  adicionarMais = false;
  value: string = 'off';
  tipoPergunta: number | null = 1;
  arquivoRequest: ArquivoRequest[] = [];

  form: FormGroup = new FormGroup({
    id: new FormControl<string | null>(null),
    enunciado: new FormControl<string | null>(null, Validators.required),
    respostaCorreta: new FormControl<string | null>(null),
    tipoProva: new FormControl<number | null>(null, Validators.required),
    serie: new FormControl<number | null>(null, Validators.required),
    assunto: new FormControl<number | null>(null, Validators.required),
    disciplina: new FormControl<number | null>(null, Validators.required),
    dificuldade: new FormControl<string | null>(null, Validators.required),
    alternativasErradas: new FormArray([]),
  });

  constructor(private provaService: ProvaService, private perguntasService: PerguntasService, private activatedRoute: ActivatedRoute, private router: Router, private messageService: MessageService) {
  }

  ngOnInit(): void {
    this.getSeries();
    this.getDisciplina();
    this.activatedRoute.params.subscribe((params) => {
      if (params['id']) {
        this.editando = true;
        this.perguntasService.getPerguntaPorId(params['id']).subscribe(pergunta => {
          this.form.patchValue({
            id: pergunta.id,
            enunciado: pergunta.enunciado,
            respostaCorreta: pergunta.respostaCorreta,
            tipoProva: tipoMap[pergunta.tipo] || null,
            serie: pergunta.serie.id,
            assunto: pergunta.assunto.id,
            disciplina: pergunta.disciplina.codigo,
            dificuldade: pergunta.nivel,
          })
          this.onDisciplinaChange(pergunta.disciplina.codigo);
          this.respostasIniciais = JSON.parse(JSON.stringify(pergunta.alternativasErradas));
          this.respostasIncorretas = JSON.parse(JSON.stringify(pergunta.alternativasErradas));
          this.preencherAlternativas(pergunta.alternativasErradas);
          this.tipoPergunta = tipoMap[pergunta.tipo] || null;
        });
      }
    })
    const tipoMap: Record<string, number> = {
      'MULTIPLAESCOLHA': 1,
      'DISSERTATIVA': 2
    };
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

  get alternativasErradas(): FormArray {
    return this.form.get('alternativasErradas') as FormArray;
  }

  cancelar() {
    this.router.navigate(['/inicio/perguntas']);
  }


  preencherAlternativas(arr: AlternativaErradaResponse[]) {
    const alternativasArray = this.form.get('alternativasErradas') as FormArray;
    alternativasArray.clear();

    arr.forEach(alternativa => {
      alternativasArray.push(new FormGroup({
        id: new FormControl(alternativa.id),
        texto: new FormControl(alternativa.texto),
        idPergunta: new FormControl(alternativa.idPergunta)
      }));
    });
  }

  removerResposta(index: number) {
    this.alternativasErradas.removeAt(index);
  }

  adicionarResposta() {
    this.alternativasErradas.push(
      new FormGroup({
        id: new FormControl(null),
        texto: new FormControl(''),
        idPergunta: new FormControl(null)
      })
    );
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

  salvar() {
    if (this.editando) {
      const alternativasArray = this.form.get('alternativasErradas') as FormArray;

      const respostasAtuais: AlternativaErradaResponse[] = alternativasArray.value;

      const removidas = this.respostasIniciais.filter(orig =>
        !respostasAtuais.some(atual => atual.id === orig.id)
      );

      const novas = respostasAtuais.filter(res => !res.id);

      const atualizadas = respostasAtuais.filter(atual => {
        const original = this.respostasIniciais.find(orig => orig.id === atual.id);
        return original && original.texto !== atual.texto;
      });

      removidas.forEach(res => this.excluirResposta(res.id));

      novas.forEach(res => {
        res.idPergunta = this.form.value.id
        this.criarAlternativaErrada(res)
      });

      atualizadas.forEach(res => this.atualizarAlternativaErrada(res));

      this.atualizarPergunta();
    } else {
      this.criarPergunta();

    }
  }

  excluirResposta(id: number) {
    this.perguntasService.deleteAlternativaErrada(id).subscribe({
      next: response => {
      },
      error: err => {
        console.log(err)
      }
    });
  }

  criarAlternativaErrada(res: AlternativaErradaResponse) {
    this.perguntasService.criarAlternativaErrada(res).subscribe({
      next: response => {
      },
      error: err => {
        console.log(err)
      }
    });
  }

  atualizarAlternativaErrada(res: AlternativaErradaResponse) {
    this.perguntasService.atualizarAlternativaErrada(res).subscribe({
      next: response => {
      },
      error: err => {
        console.log(err)
      }
    });
  }

  private atualizarPergunta() {
    let pergunta: PerguntasResponse = {
      id: this.form.value.id,
      enunciado: this.form.value.enunciado,
      respostaCorreta: this.form.value.respostaCorreta,
      tipo: this.form.value.tipoProva,
      nivel: this.form.value.dificuldade,
      serie: this.form.value.serie,
      assunto: this.form.value.assunto,
    }

    this.perguntasService.atualizarPergunta(pergunta).subscribe({
      next: response => {
        this.messageService.add({
          severity: 'success',
          summary: 'Sucesso',
          detail: 'Pergunta Atualizada.',
        });

        setTimeout(() => {
          this.router.navigate(['/inicio/perguntas']);
        }, 1000);
      },
      error: err => {
        console.log(err)
      }
    })
  }

  private criarPergunta() {
    const formData = new FormData();

    let pergunta: PostPerguntaRequest = {
      enunciado: this.form.value.enunciado,
      respostaCorreta: this.form.value.respostaCorreta,
      tipo: this.form.value.tipoProva,
      dificuldade: this.form.value.dificuldade,
      professor: 0,
      serie: this.form.value.serie,
      assunto: this.form.value.assunto,
      alternativasErradas: this.form.value.alternativasErradas.map((alt: AlternativaErradaResponse) => ({
        texto: alt.texto
      }))
    }
    formData.append("request", new Blob([JSON.stringify(pergunta)], { type: "application/json" }));

    if (this.arquivoRequest.length > 0 && this.arquivoRequest[0].arquivo) {
      formData.append("arquivo", this.arquivoRequest[0].arquivo);
    }

    this.perguntasService.criarPergunta(formData).subscribe({
      next: response => {
        this.messageService.add({
          severity: 'success',
          summary: 'Sucesso',
          detail: 'Pergunta cadastrada com sucesso.',
        });
        this.adicionarMais = true;
      },
      error: (err: any) => {
        console.log(err)
      }
    })
  }

  atualizarTipoPergunta(value: any) {
    this.tipoPergunta = value
  }

  finalizarCadastro() {
    this.router.navigate(['/inicio/perguntas']);
  }

  adicionarOutraPergunta() {
    this.adicionarMais = false
    this.form.reset();
    this.arquivoRequest = [];
    this.router.navigate(['/inicio/perguntas/novo']);
  }

  onDisciplinaChange(disciplinaId: number): void {
    const disciplinaSelecionada = this.disciplinas.find(d => d.codigo === disciplinaId);
    this.assuntoResponse = disciplinaSelecionada ? disciplinaSelecionada.assuntos : [];
    if (!this.editando) {
      this.form.patchValue({ assunto: null });
    }
  }

  excluir(product: any) {
    const index = this.arquivoRequest.indexOf(product);
    if (index !== -1) {
      this.arquivoRequest.splice(index, 1);
    }
  }

  selecionarImagem(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (!file.type.startsWith('image/') || file.size > 4_194_304) {
      input.value = '';
      this.messageService.add({ severity: 'error', summary: 'Imagem inválida', detail: 'Selecione uma imagem de até 4 MB.' });
      return;
    }
    this.arquivoRequest = [];
    this.addDocumento(file);
    input.value = '';
  }

  addDocumento(file: File) {
    const arquivo: ArquivoRequest = {
      dataDocumento: new Date(),
      nomeArquivo: file.name,
      arquivo: file,
    };
    this.arquivoRequest.push(arquivo);
  }
}
