import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from "@angular/common/http";
import {Observable, take} from "rxjs";
import {
  AlternativaErradaRequest,
  AlternativaErradaResponse,
  AssuntoResponse,
  PerguntaResponse, PerguntasResponse, PostPerguntaRequest,
  SerieResponse,
  QuestaoVinculavel, TextoBase, TextoBaseDados, TextoBaseResumo,
  ValidacaoInclusaoResponse
} from "./perguntas.interface";
import {environment} from '../../../environments/environment';
import {StorageService} from '../../guards/storage.service';

@Injectable({
  providedIn: 'root'
})

export class PerguntasService {
  private url = environment.url;

  constructor(private http: HttpClient,private storage: StorageService) {
  }

  validacoesInclusaoDocumento(cdCentrus: number): Observable<ValidacaoInclusaoResponse> {
    return this.http.get<ValidacaoInclusaoResponse>(`${this.url}/validar-inclusao/${cdCentrus}`);
  }

  getPerguntas(): Observable<PerguntaResponse[]> {
    return this.http.get<PerguntaResponse[]>(`${this.url}/api/perguntas`, {
      headers: this.getHeaders()
    });
  }

  listarTextosBase(): Observable<TextoBaseResumo[]> {
    return this.http.get<TextoBaseResumo[]>(`${this.url}/api/perguntas/textos-base`, { headers: this.getHeaders() });
  }

  buscarTextoBase(id: string): Observable<TextoBase> {
    return this.http.get<TextoBase>(`${this.url}/api/perguntas/textos-base/${id}`, { headers: this.getHeaders() });
  }

  listarQuestoesVinculaveis(): Observable<QuestaoVinculavel[]> {
    return this.http.get<QuestaoVinculavel[]>(`${this.url}/api/perguntas/textos-base/questoes`, { headers: this.getHeaders() });
  }

  salvarTextoBase(dados: TextoBaseDados, id: string | null): Observable<TextoBase> {
    const url = `${this.url}/api/perguntas/textos-base`;
    const opcoes = { headers: this.getHeaders() };
    return id ? this.http.put<TextoBase>(`${url}/${id}`, dados, opcoes) : this.http.post<TextoBase>(url, dados, opcoes);
  }

  getSeries(): Observable<SerieResponse[]> {
    return this.http.get<SerieResponse[]>(`${this.url}/api/serie/professor`, {headers: this.getHeaders()});
  }

  getHeaders(): HttpHeaders {
    const token = this.storage.getItem('jwt_token');
    return new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      Accept: 'application/json'
    });
  }

  getUploadHeaders(): HttpHeaders {
    const token = this.storage.getItem('jwt_token');
    return new HttpHeaders({
      Authorization: `Bearer ${token}`
      // não define Content-Type aqui!
    });
  }

  getPerguntaPorId(id: string): Observable<PerguntaResponse> {
    return this.http.get<PerguntaResponse>(`${this.url}/api/perguntas/${id}`, {headers: this.getHeaders()});
  }

  getAssunto() {
    return this.http.get<AssuntoResponse[]>(`${this.url}/api/assunto`, {headers: this.getHeaders()});
  }

  getDificuldade() {
    return this.http.get<SerieResponse[]>(`${this.url}/api/serie`, {headers: this.getHeaders()});
  }

  deleteAlternativaErrada(id: number): Observable<any> {
    return this.http.delete<any>(`${this.url}/api/alternativa-errada/${id}`, {headers: this.getHeaders()});
  }

  criarAlternativaErrada(res: AlternativaErradaRequest): Observable<any> {
    return this.http.post<any>(`${this.url}/api/alternativa-errada`,res, {headers: this.getHeaders()});
  }

  atualizarAlternativaErrada(res: AlternativaErradaResponse): Observable<any> {
    return this.http.put<any>(`${this.url}/api/alternativa-errada/${res.id}`,res, {headers: this.getHeaders()});
  }

  atualizarPergunta(pergunta: PerguntasResponse) {
    return this.http.put<any>(`${this.url}/api/perguntas`,pergunta, {headers: this.getHeaders()});
  }

  criarPergunta(data: FormData) {
    return this.http.post<any>(`${this.url}/api/perguntas`,data, {headers: this.getUploadHeaders()});
  }

  excluirPergunta(id: number) {
      return this.http.delete<any>(`${this.url}/api/perguntas/${id}`, {headers: this.getHeaders()});
  }
}
