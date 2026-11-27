export interface PostProfessorRequest {
  nome: string;
  email: string;
  senha: string;
  disciplina: number[];
  serie: number[];
  escola: string;
  tipo: 'PROFESSOR';
}

export interface ResetSenhaRequest {
  senha: string;
}
export interface LoginRequest {
  email: string;
  password: string;
}

export interface Materia {
  codigo: number;
  descricao: string;
}

export interface Serie {
  id: number;
  nome: string;
}

export interface Escola {
  id: number;
  nome: string;
}
