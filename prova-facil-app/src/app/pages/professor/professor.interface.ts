import { Materia, Serie } from '../auth/interface/login.interface';

export interface ProfessorGestao {
  id: number;
  nome: string;
  email: string;
  escolaNome: string | null;
  ativo: boolean;
  disciplinas: Materia[];
  series: Serie[];
}

export interface VinculosProfessor {
  disciplinaIds: number[];
  serieIds: number[];
}
