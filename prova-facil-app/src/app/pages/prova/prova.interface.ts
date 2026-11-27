export interface PostSerieRequest {
  nome: string;
}
export interface ProvaRequest {
  totalQuestoes: number;
  facil: number;
  medio: number;
  dificil: number;
  nota: number;
  serie: number;
  disciplina: number;
  assunto: number[];
}

export interface AssuntoResponse {
  id: number;
  nome: string;
}

export interface DisciplinaResponse {
  codigo: number;
  descricao: string;
  assuntos: AssuntoResponse[];
}

export interface ProvaVersaoResumo {
  id: number;
  criadaEm: string;
  disciplina: string;
  serie: string;
  totalQuestoes: number;
}

export interface ProvaHistorico {
  versoes: ProvaVersaoResumo[];
  temProxima: boolean;
}

export interface QuestaoDaProva {
  numero: number;
  perguntaId: number;
  enunciado: string;
  tipo: string;
  grupoImpressao: string;
  textoBase: string | null;
  alternativas: string[];
  alternativaCorreta: number | null;
  respostaCorreta: string | null;
}

export interface ProvaVersaoDetalhe {
  versao: ProvaVersaoResumo;
  questoes: QuestaoDaProva[];
}
