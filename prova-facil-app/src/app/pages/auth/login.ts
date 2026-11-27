import {AppAuthLayout} from '../../layout/component/app.auth-layout';
import {Component} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Router, RouterModule} from '@angular/router';
import {ButtonModule} from 'primeng/button';
import {InputTextModule} from 'primeng/inputtext';
import {PasswordModule} from 'primeng/password';
import {LoginService} from './service/login.service';
import {MessageService} from 'primeng/api';
import {LoginRequest, PostProfessorRequest} from './interface/login.interface';
import {Toast} from 'primeng/toast';
import {NgIf} from '@angular/common';
import {Dialog} from 'primeng/dialog';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [AppAuthLayout, ButtonModule, InputTextModule, PasswordModule, FormsModule, RouterModule, Toast, NgIf, Dialog],
  template: `
    <p-toast />
    <app-auth-layout title="Entrar" description="Acesse sua conta para continuar.">
      <form class="pf-form" #loginForm="ngForm" (ngSubmit)="login()">
        <div class="pf-field">
          <label for="login-email">E-mail</label>
          <input pInputText id="login-email" type="email" autocomplete="username" placeholder="nome@exemplo.com"
                 [(ngModel)]="email" name="email" #emailField="ngModel" required />
          <span *ngIf="emailField.invalid && emailField.touched" class="text-red-700 text-sm">
            Informe seu e-mail.
          </span>
        </div>
        <div class="pf-field">
          <label for="login-senha">Senha</label>
          <p-password inputId="login-senha" name="password" autocomplete="current-password"
                      [(ngModel)]="password" #passwordField="ngModel" [toggleMask]="true" [feedback]="false"
                      [fluid]="true" required />
          <span *ngIf="passwordField.invalid && passwordField.touched" class="text-red-700 text-sm">
            Informe sua senha.
          </span>
        </div>
        <button pButton type="submit" label="Entrar" class="w-full" [disabled]="loginForm.invalid"></button>
        <div class="pf-auth-links">
          <a routerLink="/auth/criar-escola">Cadastrar escola</a>
          <button type="button" (click)="isRecuperarSenha = true">Esqueceu a senha?</button>
        </div>
      </form>
    </app-auth-layout>

    <p-dialog styleClass="pf-dialog" header="Recuperar senha" [modal]="true" [(visible)]="isRecuperarSenha">
      <form class="pf-form" #recuperacaoForm="ngForm" (ngSubmit)="recuperarSenha()">
        <div class="pf-field">
          <label for="email-recuperacao">E-mail</label>
          <input pInputText id="email-recuperacao" type="email" autocomplete="email" placeholder="nome@exemplo.com"
                 [(ngModel)]="emailRecuperacao" name="emailRecuperacao" required email />
        </div>
        <div class="pf-actions">
          <p-button label="Enviar link" type="submit" [disabled]="recuperacaoForm.invalid" />
          <p-button label="Cancelar" severity="secondary" [outlined]="true" (onClick)="isRecuperarSenha = false" />
        </div>
      </form>
    </p-dialog>
  `
})
export class Login {
  email: string = '';
  emailRecuperacao: string = '';
  password: string = '';
  isRecuperarSenha: boolean = false

  constructor(private loginService: LoginService, private messageService: MessageService, private router: Router) {
  }

  login(): void {
    if (!this.email || !this.password) return;

    const request: LoginRequest = {
      email: this.email,
      password: this.password,
    };

    this.loginService.loginProfessor(request).subscribe({
      next: response => {
        this.router.navigate(['/inicio']);
      },
      error: err => {
        this.messageService.add({
          severity: 'error',
          summary: 'Erro',
          detail: 'Nome de usuário ou senha incorreta.'
        });
      }
    });
  }

  recuperarSenha() {
    this.loginService.recuperarSenha(this.emailRecuperacao).subscribe({
      next: response => {
        this.messageService.add({
          severity: 'success',
          summary: 'Sucesso',
          detail: 'E-mail de recuperação de senha enviado com sucesso!.'
        });
        setTimeout(() => {
          this.isRecuperarSenha = false
        }, 1000)
      },
      error: err => {
        this.messageService.add({
          severity: 'error',
          summary: 'Erro',
          detail: 'Nome de usuário ou senha incorreta.'
        });
      }
    });
  }
}
