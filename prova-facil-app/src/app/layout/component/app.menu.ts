import {Component} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterModule} from '@angular/router';
import {MenuItem} from 'primeng/api';
import {StorageService} from '../../guards/storage.service';
import {AppMenuitem} from './app.menuitem';
import {LoginService} from '../../pages/auth/service/login.service';

@Component({
  selector: 'app-menu',
  standalone: true,
  imports: [CommonModule, AppMenuitem, RouterModule],
  template: `
    <ul class="layout-menu">
      <ng-container *ngFor="let item of model; let i = index">
        <li app-menuitem *ngIf="!item.separator" [item]="item" [index]="i" [root]="true"></li>
        <li *ngIf="item.separator" class="menu-separator"></li>
      </ng-container>
    </ul> `
})
export class AppMenu {
  model: MenuItem[] = [];
  constructor(private loginService: LoginService, private storage: StorageService) {
  }

  ngOnInit() {
    const roles = this.loginService.getRoles();
    const idEscola = this.storage.getItem('user_id');
    this.model = [
      {
        label: 'Navegação',
        icon: 'pi pi-fw pi-briefcase',
        routerLink: ['/pages'],
        items: [
          {
            label: 'Início',
            icon: 'pi pi-fw pi-home',
            routerLink: ['/inicio']
          },
          {
            label: 'Questões',
            icon: 'bi bi-file-earmark-medical',
            items: [
              {
                label: 'Banco de questões',
                icon: 'bi bi-search',
                routerLink: ['/inicio/perguntas']
              },
              {
                label: 'Nova questão',
                icon: 'bi bi-clipboard-plus',
                routerLink: ['/inicio/perguntas/novo']
              }
            ],
            visible: ['ADMIN','USER'].some(r => roles.includes(r))
          },
          {
            label: 'Séries',
            icon: 'bi bi-mortarboard',
            routerLink: ['/inicio/serie'],
            visible: ['ADMIN','USER'].some(r => roles.includes(r))
          },
          {
            label: 'Assuntos',
            icon: 'bi bi-book',
            routerLink: ['/inicio/assunto'],
            visible: ['ADMIN','USER'].some(r => roles.includes(r))
          },
          {
            label: 'Gerar prova',
            icon: 'bi bi-journal-text',
            routerLink: ['/inicio/prova'],
            visible: ['ADMIN','USER'].some(r => roles.includes(r))
          },
          {
            label: 'Dados da escola',
            icon: 'bi bi-building',
            routerLink: [`/inicio/escola/${idEscola}`],
            visible: ['ADMIN','ESCOLA'].some(r => roles.includes(r))
          },
          {
            label: 'Cadastrar escola',
            icon: 'pi pi-plus',
            routerLink: ['/inicio/escola'],
            visible: ['ADMIN','ESCOLA'].some(r => roles.includes(r))
          },
         /* {
            label: 'Ler Gabarito',
            icon: 'bi bi-clipboard-check',
            routerLink: ['/inicio/gabarito']
          }*/
        ]
      }
    ];
  }
}
