import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, OnDestroy, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { Panel } from 'primeng/panel';
import { TableModule } from 'primeng/table';
import { finalize, forkJoin } from 'rxjs';
import { ProvaHistorico, ProvaVersaoDetalhe } from '../prova.interface';
import { ProvaService } from '../prova.service';

@Component({
  selector: 'app-prova-historico',
  imports: [ButtonModule, DatePipe, Panel, RouterLink, TableModule],
  templateUrl: './prova-historico.component.html'
})
export class ProvaHistoricoComponent implements OnInit, OnDestroy {
  private readonly api = inject(ProvaService);
  private readonly sanitizer = inject(DomSanitizer);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly versaoId = inject(ActivatedRoute).snapshot.paramMap.get('id');
  protected historico?: ProvaHistorico;
  protected detalhe?: ProvaVersaoDetalhe;
  protected pagina = 0;
  protected carregando = false;
  protected erro = '';
  protected pdfUrl?: SafeResourceUrl;
  protected pdfArquivo?: string;

  ngOnInit(): void {
    this.carregar();
  }

  ngOnDestroy(): void {
    if (this.pdfArquivo) URL.revokeObjectURL(this.pdfArquivo);
  }

  protected carregar(): void {
    if (this.versaoId) this.carregarDetalhe(this.versaoId);
    else this.listar(this.pagina);
  }

  protected listar(pagina: number): void {
    this.carregando = true;
    this.erro = '';
    this.api.listarVersoes(pagina).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.carregando = false)
    ).subscribe({
      next: historico => {
        this.historico = historico;
        this.pagina = pagina;
      },
      error: () => this.erro = 'Não foi possível carregar o histórico de provas.'
    });
  }

  protected letra(posicao: number): string {
    return String.fromCharCode(64 + posicao);
  }

  private carregarDetalhe(id: string): void {
    this.carregando = true;
    this.erro = '';
    forkJoin({ detalhe: this.api.buscarVersao(id), pdf: this.api.buscarPdf(id) }).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.carregando = false)
    ).subscribe({
      next: ({ detalhe, pdf }) => {
        this.detalhe = detalhe;
        if (this.pdfArquivo) URL.revokeObjectURL(this.pdfArquivo);
        this.pdfArquivo = URL.createObjectURL(pdf);
        this.pdfUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.pdfArquivo);
      },
      error: erro => this.erro = erro.status === 404
        ? 'Versão da prova não encontrada.'
        : 'Não foi possível abrir a versão da prova.'
    });
  }
}
