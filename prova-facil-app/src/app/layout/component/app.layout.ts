import { DOCUMENT } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { LoginService } from '../../pages/auth/service/login.service';
import { StorageService } from '../../guards/storage.service';
import { LayoutService } from '../service/layout.service';

interface LinkMenu {
  label: string;
  url: string;
  icon: string;
}

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [RouterLink, RouterOutlet],
  templateUrl: './app.layout.html'
})
export class AppLayout {
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);
  private readonly login = inject(LoginService);
  private readonly storage = inject(StorageService);
  protected readonly layout = inject(LayoutService);
  private readonly userId = this.storage.getItem('user_id');
  private readonly roles = this.login.getRoles();
  private readonly menuKey = `prova-facil:menu:${this.userId ?? 'local'}`;
  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map(event => event.urlAfterRedirects)
    ),
    { initialValue: this.router.url }
  );

  protected readonly nome = this.login.getUsuarioLogado() || 'Usuário';
  protected readonly iniciais = this.nome.trim().split(/\s+/).slice(0, 2).map(nome => nome[0]).join('').toUpperCase();
  protected readonly menuFixo = signal(this.storage.getItem(this.menuKey) !== 'fechado');
  protected readonly menuMobile = signal(false);
  protected readonly busca = signal('');
  protected readonly atalhosAbertos = signal(false);
  protected readonly recolhidos = signal<string[]>([]);
  protected readonly inicio: LinkMenu = { label: 'Início', url: '/inicio', icon: 'pi-home' };
  protected readonly grupos = this.criarGrupos();
  private readonly links = [this.inicio, ...this.grupos.flatMap(grupo => grupo.itens)];
  protected readonly atalhos = this.links.filter(item => ['/inicio/perguntas/novo', '/inicio/prova', `/inicio/escola/${this.userId}`].includes(item.url));
  protected readonly titulo = computed(() => this.links.find(item => this.estaAtivo(item))?.label ?? 'Início');
  protected readonly resultados = computed(() => {
    const busca = this.normalizar(this.busca().trim());
    return busca ? this.links.filter(item => this.normalizar(item.label).includes(busca)) : [];
  });

  protected estaAtivo(item: LinkMenu): boolean {
    const caminho = this.url().split(/[?#]/, 1)[0];
    if (item.url === '/inicio/perguntas') {
      return caminho === item.url || /^\/inicio\/perguntas\/\d+$/.test(caminho);
    }
    return caminho === item.url || (
      ['/inicio/serie', '/inicio/assunto', '/inicio/perguntas/textos-base', '/inicio/prova/historico'].includes(item.url)
      && caminho.startsWith(item.url + '/')
    );
  }

  protected alternarGrupo(titulo: string): void {
    this.recolhidos.update(grupos => grupos.includes(titulo)
      ? grupos.filter(grupo => grupo !== titulo)
      : [...grupos, titulo]);
  }

  protected alternarMenu(): void {
    this.menuFixo.update(fixo => !fixo);
    this.storage.setItem(this.menuKey, this.menuFixo() ? 'aberto' : 'fechado');
  }

  protected fecharMenu(): void {
    this.menuMobile.set(false);
    this.atalhosAbertos.set(false);
    this.busca.set('');
  }

  protected alternarTema(): void {
    this.layout.layoutConfig.update(config => ({ ...config, darkTheme: !config.darkTheme }));
  }

  protected pularParaConteudo(event: Event): void {
    event.preventDefault();
    this.document.getElementById('conteudo-principal')?.focus();
  }

  protected sair(): void {
    this.login.logout();
  }

  private criarGrupos(): { titulo: string; itens: LinkMenu[] }[] {
    const grupos: { titulo: string; itens: LinkMenu[] }[] = [];
    if (this.roles.includes('ADMIN') || this.roles.includes('USER')) {
      grupos.push(
        { titulo: 'Avaliações', itens: [
          { label: 'Banco de questões', url: '/inicio/perguntas', icon: 'pi-list' },
          { label: 'Nova questão', url: '/inicio/perguntas/novo', icon: 'pi-plus-circle' },
          { label: 'Textos-base', url: '/inicio/perguntas/textos-base', icon: 'pi-align-left' },
          { label: 'Gerar prova', url: '/inicio/prova', icon: 'pi-file' },
          { label: 'Histórico de provas', url: '/inicio/prova/historico', icon: 'pi-history' }
        ] },
        { titulo: 'Cadastros', itens: [
          { label: 'Séries', url: '/inicio/serie', icon: 'pi-graduation-cap' },
          { label: 'Assuntos', url: '/inicio/assunto', icon: 'pi-book' }
        ] }
      );
    }
    if (this.roles.includes('ADMIN') || this.roles.includes('ESCOLA')) {
      const itens: LinkMenu[] = [
        { label: 'Professores', url: '/inicio/professores', icon: 'pi-users' },
        { label: 'Cadastrar escola', url: '/inicio/escola', icon: 'pi-plus' }
      ];
      if (this.userId) itens.unshift({ label: 'Dados da escola', url: `/inicio/escola/${this.userId}`, icon: 'pi-building' });
      grupos.push({ titulo: 'Escola', itens });
    }
    return grupos;
  }

  private normalizar(texto: string): string {
    return texto.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
  }
}
