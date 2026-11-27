import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { InputText } from 'primeng/inputtext';
import { ButtonDirective } from 'primeng/button';
import { Panel } from 'primeng/panel';
import { Select } from 'primeng/select';
import { Textarea } from 'primeng/textarea';
import { PerguntasService } from '../perguntas.service';
import { QuestaoVinculavel } from '../perguntas.interface';

@Component({
  standalone: true,
  selector: 'app-texto-base-form',
  imports: [FormsModule, ReactiveFormsModule, RouterLink, ButtonDirective, InputText, Panel, Select, Textarea],
  templateUrl: './texto-base-form.component.html',
  styleUrl: './texto-base-form.component.scss'
})
export class TextoBaseFormComponent {
  private readonly perguntas = inject(PerguntasService);
  private readonly router = inject(Router);
  readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id');
  readonly form = inject(FormBuilder).nonNullable.group({
    titulo: ['', [Validators.required, Validators.maxLength(150)]],
    texto: ['', [Validators.required, Validators.maxLength(20_000)]]
  });

  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly erroCarga = signal('');
  readonly erroSalvar = signal('');
  readonly questaoSelecionada = signal<number | null>(null);
  readonly vinculadas = signal<QuestaoVinculavel[]>([]);
  private readonly questoes = signal<QuestaoVinculavel[]>([]);
  readonly disponiveis = computed(() => {
    const incluidos = new Set(this.vinculadas().map(questao => questao.id));
    return this.questoes().filter(questao =>
      !incluidos.has(questao.id) && (questao.textoBaseId == null || questao.textoBaseId === Number(this.id)));
  });

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erroCarga.set('');
    forkJoin({
      bloco: this.id ? this.perguntas.buscarTextoBase(this.id) : of(null),
      questoes: this.perguntas.listarQuestoesVinculaveis()
    }).subscribe({
      next: ({ bloco, questoes }) => {
        this.questoes.set(questoes);
        if (bloco) {
          this.form.setValue({ titulo: bloco.titulo, texto: bloco.texto });
          const porId = new Map(questoes.map(questao => [questao.id, questao]));
          const vinculadas = bloco.questaoIds.flatMap(id => {
            const questao = porId.get(id);
            return questao ? [questao] : [];
          });
          this.vinculadas.set(vinculadas);
        }
        this.carregando.set(false);
      },
      error: erro => {
        this.erroCarga.set(erro.status === 404 ? 'Texto-base não encontrado.' : 'Não foi possível carregar o formulário.');
        this.carregando.set(false);
      }
    });
  }

  vincular(): void {
    const questao = this.disponiveis().find(item => item.id === this.questaoSelecionada());
    if (!questao) return;
    this.vinculadas.update(itens => [...itens, questao]);
    this.questaoSelecionada.set(null);
  }

  mover(indice: number, deslocamento: -1 | 1): void {
    const destino = indice + deslocamento;
    if (destino < 0 || destino >= this.vinculadas().length) return;
    this.vinculadas.update(itens => {
      const ordenados = [...itens];
      [ordenados[indice], ordenados[destino]] = [ordenados[destino], ordenados[indice]];
      return ordenados;
    });
  }

  desvincular(id: number): void {
    this.vinculadas.update(itens => itens.filter(item => item.id !== id));
  }

  salvar(): void {
    const { titulo, texto } = this.form.getRawValue();
    if (this.form.invalid || !titulo.trim() || !texto.trim() || this.salvando()) return;

    this.erroSalvar.set('');
    this.salvando.set(true);
    this.perguntas.salvarTextoBase({
      titulo: titulo.trim(), texto: texto.trim(), questaoIds: this.vinculadas().map(questao => questao.id)
    }, this.id).subscribe({
      next: () => this.router.navigate(['/inicio/perguntas/textos-base']),
      error: erro => {
        this.salvando.set(false);
        this.erroSalvar.set(erro.status === 409
          ? 'Uma questão foi vinculada a outro texto-base. Remova-a ou reabra o formulário para recarregar as opções.'
          : erro.status === 404
            ? 'Um dos registros selecionados não está mais disponível.'
            : 'Não foi possível salvar o texto-base. Tente novamente.');
      }
    });
  }
}
