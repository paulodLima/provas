import {ApplicationConfig, provideZoneChangeDetection} from '@angular/core';
import {provideRouter, withEnabledBlockingInitialNavigation, withInMemoryScrolling} from '@angular/router';
import Aura from '@primeng/themes/aura';
import {definePreset} from '@primeng/themes';
import {routes} from './app.routes';
import {provideClientHydration, withEventReplay} from '@angular/platform-browser';
import {provideAnimationsAsync} from '@angular/platform-browser/animations/async';
import {providePrimeNG} from 'primeng/config';
import {provideEnvironmentNgxMask} from 'ngx-mask';
import {HTTP_INTERCEPTORS, provideHttpClient, withInterceptors} from '@angular/common/http';
import {authInterceptor} from './guards/auth.interceptor';
import {MessageService} from 'primeng/api';

const provaFacilTheme = definePreset(Aura, {
  semantic: {
    primary: {
      50: '#f4f5ef', 100: '#e9ecdf', 200: '#d6dcc7', 300: '#afb695',
      400: '#858f72', 500: '#4f5a49', 600: '#46513f', 700: '#3e4839',
      800: '#353d30', 900: '#2a3126', 950: '#1b2119'
    }
  }
});

export const appConfig: ApplicationConfig = {
  providers: [provideZoneChangeDetection({eventCoalescing: true}),
    provideRouter(routes, withInMemoryScrolling({
      anchorScrolling: 'enabled',
      scrollPositionRestoration: 'enabled'
    }), withEnabledBlockingInitialNavigation()),
    MessageService,
    provideClientHydration(withEventReplay()),
    provideEnvironmentNgxMask(),
    provideHttpClient(
      withInterceptors([authInterceptor])
    ),
    provideAnimationsAsync(),
    providePrimeNG({
        theme: {preset: provaFacilTheme, options: {darkModeSelector: '.app-dark'}}, translation: {
          accept: 'Confirmar',
          reject: 'Cancelar',
          dayNames: ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado'],
          dayNamesShort: ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'],
          dayNamesMin: ['Do', 'Se', 'Te', 'Qa', 'Qi', 'Se', 'Sa'],
          monthNames: ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho', 'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'],
          monthNamesShort: ['Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun', 'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez'],
          today: 'Hoje',
          clear: 'Limpar',
          weekHeader: 'Sem',
          firstDayOfWeek: 0,
          dateFormat: 'dd/mm/yy'
        }
      })
  ]
};
