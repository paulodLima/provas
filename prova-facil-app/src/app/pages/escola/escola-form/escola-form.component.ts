import {Component, EventEmitter, OnInit, Output} from '@angular/core';
import {FormBuilder, FormControl, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {Toast} from 'primeng/toast';
import {ConfirmDialog} from 'primeng/confirmdialog';
import {Panel} from 'primeng/panel';
import {NgIf} from '@angular/common';
import {ButtonDirective} from 'primeng/button';
import {ConfirmationService, MessageService, PrimeTemplate} from 'primeng/api';
import {EscolaResponse, PostEscolaRequest, STATE_OPTIONS} from '../escola.interface';
import {Select} from 'primeng/select';
import {InputText} from 'primeng/inputtext';
import {
  AlternativaErradaResponse,
  ArquivoRequest,
  DetalheArquivo,
  PostPerguntaRequest
} from '../../perguntas/perguntas.interface';
import {EscolaService} from '../escola.service';
import {ActivatedRoute, Router} from '@angular/router';

@Component({
  selector: 'app-escola-form',
  imports: [
    Toast,
    ConfirmDialog,
    Panel,
    ReactiveFormsModule,
    NgIf,
    ButtonDirective,
    PrimeTemplate,
    Select,
    InputText,
  ],
  providers: [ConfirmationService, MessageService],
  templateUrl: './escola-form.component.html',
  standalone: true,
  styleUrl: './escola-form.component.scss'
})
export class EscolaFormComponent implements OnInit {
  form: FormGroup;
  estados = STATE_OPTIONS;
  arquivoRequest: ArquivoRequest[] = [];
  escola!: EscolaResponse;
  id!: number
  @Output() salvar = new EventEmitter<any>();
  @Output() cancelar = new EventEmitter<void>();


  constructor(private fb: FormBuilder, private service: EscolaService, private router: Router, private messageService: MessageService, private activatedRoute: ActivatedRoute) {
    this.form = this.fb.group({
      nome: ['', Validators.required],
      email: ['', [Validators.required, Validators.email]],
      estado: ['', Validators.required],
    });
  }

  ngOnInit(): void {
    this.activatedRoute.params.subscribe((params) => {
      if (params['id']) {
        this.service.buscarEscolaPorId(params['id']).subscribe({
          next: response => {
            this.id = response.id
            this.escola = response
            this.form.patchValue({
              nome: this.escola.nome,
              email: this.escola.email,
              estado: this.escola.estado,
            })
          },
          error: params => {
          }
        })
      }
    });
  }

  cadastraEscola() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const formData = new FormData();

    let escola: PostEscolaRequest = {
      nome: this.form.value.nome,
      email: this.form.value.email,
      estado: this.form.value.estado,
    }
    formData.append("request", new Blob([JSON.stringify(escola)], {type: "application/json"}));
    this.arquivoRequest.forEach(file => formData.append('arquivos', file.arquivo, file.nomeArquivo));

    if (this.id) {
      this.service.editarEscola(this.id, formData).subscribe({
        next: response => {
          this.messageService.add({
            severity: 'success',
            summary: 'Sucesso',
            detail: 'Escola Atualizada com sucesso.',
          });
          this.form.reset
          this.arquivoRequest = []
          setTimeout(() => {
          this.router.navigate(['/inicio']);
          }, 1000);
        },
        error: (err: any) => {
          console.log(err)
        }
      })
    } else {
      this.service.cadastrarEscola(formData).subscribe({
        next: response => {
          this.messageService.add({
            severity: 'success',
            summary: 'Sucesso',
            detail: 'Escola cadastrada com sucesso.',
          });
          this.form.reset
          this.arquivoRequest = []
          this.salvar.emit(response);
        },
        error: (err: any) => {
          console.log(err)
        }
      })
    }
  }

  selecionarImagem(event: Event, nome: string): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.arquivoRequest = this.arquivoRequest.filter(arquivo => arquivo.nomeArquivo !== nome);
    if (!file.type.startsWith('image/') || file.size > 4_194_304) {
      input.value = '';
      this.messageService.add({ severity: 'error', summary: 'Imagem inválida', detail: 'Selecione uma imagem de até 4 MB.' });
      return;
    }
    this.addDocumento(file, nome);
  }

  verificarTamanho(event: any) {
    const arquivo = event.files[0];
    const tamanhoMax = 4194304; // 4 MB
    if (arquivo.size > tamanhoMax) {
      alert('Arquivo muito grande! Máximo permitido: 4MB.');
      event.files = []; // limpa a seleção
    }
  }

  addDocumento(file: File, nome: string) {
    const novoFile = new File([file], nome, {type: file.type});
    const arquivo: ArquivoRequest = {
      dataDocumento: new Date(),
      nomeArquivo: nome,
      arquivo: novoFile,
    };
    this.arquivoRequest.push(arquivo);
  }

  cancelarCadastro() {
    this.cancelar.emit();
  }
}
