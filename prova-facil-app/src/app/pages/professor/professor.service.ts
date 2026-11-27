import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { LoginService } from '../auth/service/login.service';
import { ProfessorGestao, VinculosProfessor } from './professor.interface';

@Injectable({
  providedIn: 'root'
})

export class ProfessorService {
  private readonly http = inject(HttpClient);
  private readonly login = inject(LoginService);
  private readonly url = `${environment.url}/api/professor`;

  listar() {
    return this.http.get<ProfessorGestao[]>(this.url, { headers: this.headers() });
  }

  editarVinculos(id: number, dados: VinculosProfessor) {
    return this.http.put<void>(`${this.url}/${id}`, dados, { headers: this.headers() });
  }

  alterarAcesso(id: number, ativo: boolean) {
    return this.http.put<void>(`${this.url}/${id}/acesso`, { ativo }, { headers: this.headers() });
  }

  private headers(): Record<string, string> {
    const token = this.login.getToken();
    return token ? { Authorization: `Bearer ${token}` } : {};
  }
}
