import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StyleClassModule } from 'primeng/styleclass';
import { AppConfigurator } from './app.configurator';
import { LayoutService } from '../service/layout.service';
import { LoginService } from '../../pages/auth/service/login.service';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [RouterLink, StyleClassModule, AppConfigurator],
  template: `
    <header class="layout-topbar">
      <div class="layout-topbar-logo-container">
        <button type="button" class="layout-menu-button layout-topbar-action" aria-label="Alternar menu"
                aria-controls="main-navigation" (click)="layoutService.onMenuToggle()">
          <i class="pi pi-bars" aria-hidden="true"></i>
        </button>
        <a class="layout-topbar-logo" routerLink="/inicio">
          <span class="pf-mark" aria-hidden="true"><i class="pi pi-book"></i></span>
          Prova Fácil
        </a>
      </div>

      <div class="layout-topbar-actions">
        @if (usuario) { <span class="pf-account" [title]="usuario">{{ usuario }}</span> }
        <button type="button" class="layout-topbar-action" [attr.aria-label]="themeLabel"
                [title]="themeLabel" (click)="toggleDarkMode()">
          <i class="pi" [class.pi-sun]="layoutService.isDarkTheme()" [class.pi-moon]="!layoutService.isDarkTheme()" aria-hidden="true"></i>
        </button>
        <div class="relative">
          <button type="button" class="layout-topbar-action" aria-label="Aparência" title="Aparência"
                  pStyleClass="@next" enterFromClass="hidden" enterActiveClass="animate-scalein"
                  leaveToClass="hidden" leaveActiveClass="animate-fadeout" [hideOnOutsideClick]="true">
            <i class="pi pi-palette" aria-hidden="true"></i>
          </button>
          <app-configurator />
        </div>
        <button type="button" class="layout-topbar-action" aria-label="Sair" title="Sair" (click)="sair()">
          <i class="pi pi-sign-out" aria-hidden="true"></i>
        </button>
      </div>
    </header>
  `
})
export class AppTopbar {
  readonly usuario: string;

  constructor(public layoutService: LayoutService, private loginService: LoginService) {
    this.usuario = loginService.getUsuarioLogado();
  }

  get themeLabel(): string {
    return this.layoutService.isDarkTheme() ? 'Ativar modo claro' : 'Ativar modo escuro';
  }

  toggleDarkMode(): void {
    this.layoutService.layoutConfig.update(state => ({ ...state, darkTheme: !state.darkTheme }));
  }

  sair(): void {
    this.loginService.logout();
  }
}
