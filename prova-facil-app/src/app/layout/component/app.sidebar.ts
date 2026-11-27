import { Component, ElementRef } from '@angular/core';
import { AppMenu } from './app.menu';

@Component({
    selector: 'app-sidebar',
    standalone: true,
    imports: [AppMenu],
    template: ` <nav class="layout-sidebar" id="main-navigation" aria-label="Navegação principal">
        <app-menu></app-menu>
    </nav>`
})
export class AppSidebar {
    constructor(public el: ElementRef) {}
}
