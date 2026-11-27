import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders, HttpResponse} from "@angular/common/http";
import {environment} from '../../../environments/environment';
import {StorageService} from '../../guards/storage.service';
import {DisciplinaResponse, ProvaHistorico, ProvaRequest, ProvaVersaoDetalhe} from './prova.interface';
import {Observable} from 'rxjs';

@Injectable({
  providedIn: 'root'
})

export class ProvaService {
  private url = environment.url;

  constructor(private http: HttpClient,private storage: StorageService) {
  }
  getHeaders(): HttpHeaders {
    const token = this.storage.getItem('jwt_token');
    return new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      Accept: 'application/json'
    });
  }

  gerar(dados: ProvaRequest) {
    return this.http.post<any>(`${this.url}/api/prova/gerar`,dados, {headers: this.getHeaders()});
  }
  getDisciplina(): Observable<DisciplinaResponse[]> {
    return this.http.get<DisciplinaResponse[]>(`${this.url}/api/disciplina/professor`, {headers: this.getHeaders()});
  }
  gerarPdf(dados: ProvaRequest): Observable<HttpResponse<Blob>> {
    return this.http.post(`${this.url}/api/prova/avaliacao/pdf`, dados, {
      headers: this.headersPdf(),
      observe: 'response',
      responseType: 'blob'
    });
  }

  listarVersoes(pagina: number): Observable<ProvaHistorico> {
    return this.http.get<ProvaHistorico>(`${this.url}/api/prova/versoes`, {
      headers: this.getHeaders(),
      params: { pagina }
    });
  }

  buscarVersao(id: string): Observable<ProvaVersaoDetalhe> {
    return this.http.get<ProvaVersaoDetalhe>(`${this.url}/api/prova/versoes/${encodeURIComponent(id)}`, {
      headers: this.getHeaders()
    });
  }

  buscarPdf(id: string): Observable<Blob> {
    return this.http.get(`${this.url}/api/prova/versoes/${encodeURIComponent(id)}/pdf`, {
      headers: this.headersPdf(),
      responseType: 'blob'
    });
  }

  private headersPdf(): HttpHeaders {
    return this.getHeaders().delete('Content-Type').set('Accept', 'application/pdf, application/json');
  }
}
