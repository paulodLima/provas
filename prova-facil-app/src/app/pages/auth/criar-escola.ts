import {AppAuthLayout} from '../../layout/component/app.auth-layout';
import {Component, OnInit} from '@angular/core';
import {Router, RouterModule} from '@angular/router';
import {ButtonModule} from 'primeng/button';
import {InputText} from 'primeng/inputtext';
import {FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators} from '@angular/forms';
import {Toast} from 'primeng/toast';
import {NgIf} from '@angular/common';
import {Select, SelectItem} from 'primeng/select';
import {PostEscolaRequest, STATE_OPTIONS} from '../escola/escola.interface';
import {LoginService} from './service/login.service';
import {ArquivoRequest} from '../perguntas/perguntas.interface';
import {EscolaService} from '../escola/escola.service';
import {MessageService} from 'primeng/api';

@Component({
  selector: 'app-access',
  standalone: true,
  imports: [AppAuthLayout, ButtonModule, InputText, ReactiveFormsModule, Toast, NgIf, Select],
  template: `
    <p-toast />
    <app-auth-layout title="Cadastrar escola" [wide]="true">
      <form class="pf-form" [formGroup]="form" (ngSubmit)="cadastraEscola()">
        <div class="pf-field">
          <label for="cadastro-nome">Nome da escola</label>
          <input pInputText id="cadastro-nome" autocomplete="organization" formControlName="nome" />
          <span *ngIf="form.get('nome')?.touched && form.get('nome')?.invalid" class="text-red-700 text-sm">Informe o nome da escola.</span>
        </div>
        <div class="pf-grid">
          <div class="pf-field">
            <label for="cadastro-email">E-mail</label>
            <input pInputText type="email" id="cadastro-email" autocomplete="email" formControlName="email" />
            <span *ngIf="form.get('email')?.touched && form.get('email')?.invalid" class="text-red-700 text-sm">Informe um e-mail válido.</span>
          </div>
          <div class="pf-field">
            <label for="cadastro-estado">Estado</label>
            <p-select inputId="cadastro-estado" [options]="estados" [filter]="true" formControlName="estado"
                      optionLabel="label" optionValue="label" placeholder="Selecione o estado" />
            <span *ngIf="form.get('estado')?.touched && form.get('estado')?.invalid" class="text-red-700 text-sm">Selecione um estado.</span>
          </div>
        </div>
        <div class="pf-grid pf-grid--wide">
          <div class="pf-field">
            <label for="cadastro-logoEscola">Logo da escola</label>
            <input class="pf-file" type="file" id="cadastro-logoEscola" accept="image/*"
                   (change)="selecionarImagem($event, 'logoEscola')" />
          </div>
          <div class="pf-field">
            <label for="cadastro-logoSecretaria">Logo da secretaria de educação</label>
            <input class="pf-file" type="file" id="cadastro-logoSecretaria" accept="image/*"
                   (change)="selecionarImagem($event, 'logoSecretaria')" />
          </div>
        </div>
        <div class="pf-actions">
          <p-button label="Cadastrar escola" type="submit" [disabled]="form.invalid || arquivoRequest.length !== 2" />
          <p-button label="Cancelar" severity="secondary" [outlined]="true" (onClick)="Cancelar()" />
        </div>
      </form>
    </app-auth-layout>
  `
})

export class CriarEscola implements OnInit{
  form: FormGroup;
  estados = STATE_OPTIONS;
  arquivoRequest: ArquivoRequest[] = [];

  constructor(
    private router: Router,
    private fb: FormBuilder,
    private loginService: LoginService,
    private service: EscolaService,
    private messageService: MessageService
  ) {
    this.form = this.fb.group({
      nome: ['', Validators.required],
      email: ['', [Validators.required, Validators.email]],
      estado: ['', Validators.required],
    });
  }

  Cancelar() {
    this.router.navigate(['/auth/login']);
  }

  ngOnInit(): void {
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

    this.service.cadastrarEscola(formData).subscribe({
      next: response => {
        this.messageService.add({
          severity: 'success',
          summary: 'Sucesso',
          detail: 'Escola cadastrada com sucesso. Será enviado um e-mail para criação da sua senha.',
        });
        this.form.reset
        this.arquivoRequest = []
        setTimeout(() => {
        this.router.navigate(['/auth/login']);
        }, 2000);
      },
      error: (err: any) => {
        console.log(err)
      }
    })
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

  addDocumento(file: File, nome: string) {
    const novoFile = new File([file], nome, {type: file.type});
    const arquivo: ArquivoRequest = {
      dataDocumento: new Date(),
      nomeArquivo: nome,
      arquivo: novoFile,
    };
    this.arquivoRequest.push(arquivo);
  }
}
