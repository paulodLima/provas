export interface TipoEventoDetailsDTO {
  tpEv: number;
  noTipoEv: string;
  sqPlano: number;
  sgPlano: string;
  noTipoDoc: string;
}

export interface TextoBaseResumo {
  id: number;
  titulo: string;
  totalQuestoes: number;
}

export interface TextoBaseDados {
  titulo: string;
  texto: string;
  questaoIds: number[];
}

export interface TextoBase extends TextoBaseDados {
  id: number;
}

export interface QuestaoVinculavel {
  id: number;
  enunciado: string;
  serie: string;
  assunto: string;
  textoBaseId?: number | null;
}

export interface ValidacaoInclusaoResponse {
  cdLocal: number;
  noLocal: string;
  tipoEventos: TipoEventoDetailsDTO[];
}

export interface SerieResponse {
  id: number
  nome: string;
}

export interface AssuntoResponse {
  disciplinaId?: number;
  editavel?: boolean;
  nome: string;
  id: number
}

export interface AssuntoResponse {
  disciplinaId?: number;
  editavel?: boolean;
  nome: string;
  id: number
}

export interface ProfessorResponse {
  nome: string;
  email: string;
  disciplina: DisciplinaAssuntoResponse;
  roles: string[];
}

export interface AlternativaErradaResponse {
  texto: string;
  id: number
  idPergunta: number
}
export interface PostAlternativaErradaResponse {
  texto: string;
}

export interface AlternativaErradaRequest {
  texto: string;
  idPergunta: number
}

export interface DisciplinaAssuntoResponse {
  texto: string;
  idPergunta: number
}

export interface PerguntaResponse {
  id: number;
  enunciado: string;
  tipo: string;
  nivel: string;
  respostaCorreta: string;
  serie: SerieResponse;
  assunto: AssuntoResponse;
  disciplina: DisciplinaResponse;
  professor: ProfessorResponse;
  dataCriacao: Date;
  alternativasErradas: AlternativaErradaResponse[];
}

export interface DisciplinaResponse {
  codigo: number;
  descricao: string;
  assuntos: AssuntoResponse[];
}

export interface PerguntasResponse {
  id: number;
  enunciado: string;
  tipo: string;
  nivel: string;
  respostaCorreta: string;
  serie: number;
  assunto: number;
}

export interface PostPerguntaRequest {
  enunciado: string;
  tipo: number;
  dificuldade: string;
  respostaCorreta: string;
  serie: number;
  assunto: number;
  professor: number;
  alternativasErradas: PostAlternativaErradaResponse[];
}

export interface ArquivoRequest {
  dataDocumento:Date;
  nomeArquivo: string;
  arquivo: File;
}

export interface DetalheArquivo {
  arquivo: File;
  dataDocumento: Date;
}
