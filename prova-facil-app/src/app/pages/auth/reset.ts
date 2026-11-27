import {AppAuthLayout} from '../../layout/component/app.auth-layout';
import {Component, OnInit} from '@angular/core';
import {ActivatedRoute, Router, RouterModule} from '@angular/router';
import {ButtonModule} from 'primeng/button';
import {Password} from 'primeng/password';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {LoginService} from './service/login.service';
import {Materia, PostProfessorRequest, ResetSenhaRequest} from './interface/login.interface';
import {Toast} from 'primeng/toast';
import {MessageService} from 'primeng/api';
import {NgIf} from '@angular/common';

@Component({
  selector: 'app-access',
  standalone: true,
  imports: [AppAuthLayout, ButtonModule, Password, FormsModule, Toast, NgIf],
  template: `
    <p-toast />
    <app-auth-layout title="Definir senha" description="Use pelo menos 8 caracteres.">
      <form class="pf-form" #senhaForm="ngForm" (ngSubmit)="cadastrar()">
        <div class="pf-field">
          <label for="nova-senha">Senha</label>
          <p-password inputId="nova-senha" name="password" autocomplete="new-password"
                      [(ngModel)]="senha" #passwordField="ngModel" [toggleMask]="true" [fluid]="true"
                      weakLabel="Fraca" mediumLabel="Média" strongLabel="Forte"
                      minlength="8" required (ngModelChange)="validarSenhas()" />
          <span *ngIf="passwordField.touched && passwordField.invalid" class="text-red-700 text-sm">
            Informe uma senha de pelo menos 8 caracteres.
          </span>
        </div>
        <div class="pf-field">
          <label for="confirmar-senha">Confirmar senha</label>
          <p-password inputId="confirmar-senha" name="confirmPassword" autocomplete="new-password"
                      [(ngModel)]="confirmarSenha" [toggleMask]="true" [fluid]="true" [feedback]="false"
                      minlength="8" required (ngModelChange)="validarSenhas()" />
          <span *ngIf="senhasNaoConferem && confirmarSenha" class="text-red-700 text-sm">
            As senhas não conferem.
          </span>
        </div>
        <div class="pf-actions">
          <p-button label="Salvar senha" type="submit" [disabled]="senhaForm.invalid || senhasNaoConferem" />
          <p-button label="Cancelar" severity="secondary" [outlined]="true" (onClick)="Cancelar()" />
        </div>
      </form>
    </app-auth-layout>
  `
})

export class Reset implements OnInit{
  senha: string = '';
  confirmarSenha: string = '';
  senhasNaoConferem: boolean = false;
  senhaInvalida: boolean = false;
  token!: string;

  constructor(private route: ActivatedRoute,private loginService: LoginService, private messageService: MessageService, private router: Router) {

  }

  cadastrar(): void {
    const request: ResetSenhaRequest = {
      senha: this.senha,
    };

    this.loginService.cadastrarSenhaProfessor(request,this.token).subscribe({
      next: response => {
        this.messageService.add({severity: 'success', summary: 'Sucesso', detail: 'Senha Cadastrada com Sucesso!'});
        setTimeout(() => this.router.navigate(['/auth/login']), 1000);
      },
      error: err => {
        const erroDetalhado = err.status === 401
          ? 'O link é inválido, venceu ou já foi usado. Volte ao login e solicite um novo link.'
          : err.error?.message ?? 'Não foi possível definir a senha. Tente novamente.';

        this.messageService.add({
          severity: 'error',
          summary: 'Erro',
          detail: erroDetalhado
        });
      }
    });
  }

  Cancelar() {
    this.router.navigate(['/auth/login']);
  }

  validarSenhas() {
    this.senhasNaoConferem = this.senha !== this.confirmarSenha;
    this.senhaInvalida = !this.senha || this.senha.trim() === '';
  }

  ngOnInit(): void {
    this.token = this.route.snapshot.paramMap.get('token')!;
  }
}
