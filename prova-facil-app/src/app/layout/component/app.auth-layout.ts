import { Component, input } from '@angular/core';

@Component({
  selector: 'app-auth-layout',
  standalone: true,
  template: `
    <main class="pf-auth">
      <div class="pf-auth-frame" [class.pf-auth-frame--wide]="wide()">
        <div class="pf-auth-main">
          <div class="pf-auth-inner">
            <div class="pf-auth-brand">
              <span class="pf-mark" aria-hidden="true"><i class="pi pi-book"></i></span>
              <p>Prova Fácil</p>
            </div>
            <section class="pf-auth-card" aria-labelledby="auth-title">
              <header>
                <h1 id="auth-title">{{ title() }}</h1>
                @if (description()) { <p>{{ description() }}</p> }
              </header>
              <ng-content />
            </section>
          </div>
        </div>
        <div class="pf-auth-photo" aria-hidden="true">
          <img src="/images/mesa-de-estudos.jpg" alt="" fetchpriority="high" />
        </div>
      </div>
    </main>
  `
})
export class AppAuthLayout {
  title = input.required<string>();
  description = input('');
  wide = input(false);
}
