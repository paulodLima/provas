import { execFileSync } from 'node:child_process';
import { randomBytes, randomUUID } from 'node:crypto';

const args = process.argv.slice(2);
const criarUsuario = args.includes('--criar-usuario');
const base = new URL(args.find(arg => !arg.startsWith('--')) ?? 'http://localhost:8080');
if (!['localhost', '127.0.0.1', '[::1]'].includes(base.hostname)) {
  throw new Error('Use apenas o endereço local do Docker Compose para homologar.');
}
const marker = randomUUID().slice(0, 8);
const password = criarUsuario ? `Prova!${randomBytes(15).toString('base64url')}` : 'Homologacao!2026';
const changedPassword = 'Homologacao!2026Atualizada';
const emailEscola = `escola-${marker}@example.test`;
const emailProfessor = `professor-${marker}@example.test`;
let auth;

function verify(label, passed) {
  if (!passed) throw new Error(label);
  console.log(`OK | ${label}`);
}

async function request(label, route, options = {}) {
  const { method = 'GET', body, authorized = false, expected = 200, format = 'json' } = options;
  const headers = {};
  if (authorized) headers.Authorization = auth;
  if (['POST', 'PUT', 'DELETE'].includes(method)) headers.Origin = base.origin;
  const isJson = body && !(body instanceof FormData);
  if (isJson) headers['Content-Type'] = 'application/json';
  let response;
  try {
    response = await fetch(new URL(route, base), {
      method, headers, body: isJson ? JSON.stringify(body) : body, signal: AbortSignal.timeout(15000)
    });
  } catch (error) {
    const detail = error.cause?.message || error.cause?.code || error.message;
    throw new Error(`${label} (${base.origin}): ${detail}`);
  }
  verify(`${label} | HTTP ${response.status} (esperado: ${expected})`, response.status === expected);
  if (format === 'bytes') return { data: Buffer.from(await response.arrayBuffer()), response };
  const raw = await response.text();
  if (format === 'json' && raw.trim()) {
    try {
      return { data: JSON.parse(raw), response };
    } catch {
      throw new Error(`${label}: resposta não é JSON`);
    }
  }
  return { data: raw, response };
}

function multipart(model) {
  const body = new FormData();
  body.append('request', new Blob([JSON.stringify(model)], { type: 'application/json' }));
  return body;
}

function resetToken(email) {
  const logs = execFileSync('docker', ['compose', 'logs', '--no-color', 'backend'], {
    encoding: 'utf8', timeout: 15000
  });
  const row = logs.split(/\r?\n/).reverse().find(line => line.includes(email) && line.includes('/auth/reset/'));
  const token = row?.match(/\/auth\/reset\/([\w.-]+)/)?.[1];
  if (!token) throw new Error(`Link local de definição de senha indisponível para ${email}`);
  return token;
}

async function setPassword(email, label, value = password) {
  await request(label, `/api/professor/reset/${resetToken(email)}`, {
    method: 'POST', body: { senha: value }
  });
}

async function login(email, role, value = password) {
  const { data, response } = await request(`Login ${role}`, '/login', {
    method: 'POST', body: { email, password: value }
  });
  auth = response.headers.get('Authorization');
  verify('Cabeçalho JWT e perfil', auth?.startsWith('Bearer ') && data.roles.includes(role));
  return data;
}

async function main() {
  const home = await request('Raiz da aplicação pelo proxy', '/', { format: 'text' });
  verify('Raiz com script Angular', /<script[^>]+src=/i.test(home.data));
  const shell = await request('Página de login pelo proxy', '/auth/login', { format: 'text' });
  verify('HTML com script Angular', /<script[^>]+src=/i.test(shell.data));
  await request('Rota de redefinição recarregável', '/auth/reset/rota-de-teste', { format: 'text' });

  const { data: series } = await request('Séries padrão', '/api/serie');
  const { data: disciplinas } = await request('Disciplinas padrão', '/api/disciplina');
  verify('Catálogos iniciais disponíveis', series.length > 0 && disciplinas.length > 0);
  const serie = series[0].id;
  const disciplina = disciplinas[0].codigo;

  const escolaPayload = { nome: `Escola Homologacao ${marker}`, email: emailEscola, estado: 'DF' };
  const { data: escola } = await request('Cadastro de escola', '/api/escola', {
    method: 'POST', body: multipart(escolaPayload)
  });
  verify('Escola criada possui ID', Number.isInteger(escola.id));
  const senhaEscola = criarUsuario ? randomBytes(18).toString('base64url') : password;
  await setPassword(emailEscola, 'Primeira senha da escola', senhaEscola);
  const escolaLogin = await login(emailEscola, 'ESCOLA', senhaEscola);
  if (!criarUsuario) {
    const { data: escolaConsultada } = await request('Consulta da escola por usuário', `/api/escola/${escolaLogin.id}`, { authorized: true });
    verify('Escola consultada corresponde ao cadastro', escolaConsultada.id === escola.id);
    await request('Edição da escola', `/api/escola/${escola.id}`, {
      method: 'POST', authorized: true, body: multipart({ ...escolaPayload, nome: `${escolaPayload.nome} editada` })
    });
    const { data: escolas } = await request('Listagem de escolas para cadastro', '/api/escola');
    verify('Escola atualizada consta na listagem', escolas.some(x => x.id === escola.id && x.nome.endsWith('editada')));
  }
  await request('Cadastro de professor vinculado à escola', '/api/professor', {
    method: 'POST', authorized: true, expected: 201, body: {
      nome: `Professor Homologacao ${marker}`, email: emailProfessor, senha: 'provisorio',
      disciplina: [disciplina], serie: [serie], escola: String(escola.id), tipo: 'PROFESSOR'
    }
  });
  await setPassword(emailProfessor, 'Primeira senha do professor');
  await login(emailProfessor, 'USER');
  if (criarUsuario) {
    console.log(`\nE-mail: ${emailProfessor}\nSenha: ${password}`);
    return;
  }
  await request('Recuperação de senha', `/api/professor/reset/${emailProfessor}`);
  await setPassword(emailProfessor, 'Redefinição de senha', changedPassword);
  const professor = await login(emailProfessor, 'USER', changedPassword);

  const { data: seriesVinculadas } = await request('Séries vinculadas ao professor', '/api/serie/professor', { authorized: true });
  verify('Série selecionada aparece no vínculo', seriesVinculadas.some(x => x.id === serie));
  const { data: disciplinasVinculadas } = await request('Disciplinas vinculadas ao professor', '/api/disciplina/professor', { authorized: true });
  verify('Disciplina selecionada aparece no vínculo', disciplinasVinculadas.some(x => x.codigo === disciplina));

  await request('Professor não altera o catálogo de séries', '/api/serie', {
    method: 'POST', authorized: true, expected: 403, format: 'text', body: { nome: 'Série global' }
  });

  const nomeAssunto = `Assunto Homologacao ${marker}`;
  await request('Cadastro de assunto', '/api/assunto/professor', {
    method: 'POST', authorized: true, expected: 201, body: { nome: nomeAssunto, disciplina }
  });
  const { data: assuntos } = await request('Listagem de assuntos do professor', '/api/assunto', { authorized: true });
  const assunto = assuntos.find(x => x.nome === nomeAssunto)?.id;
  verify('Assunto aparece na listagem', Number.isInteger(assunto));
  await request('Edição do assunto', `/api/assunto/${assunto}`, {
    method: 'PUT', authorized: true, expected: 204, body: { nome: `${nomeAssunto} editado`, disciplinaId: disciplina }
  });
  const { data: leituraAssunto } = await request('Consulta individual do assunto', `/api/assunto/${assunto}`, { authorized: true });
  verify('Assunto contém o nome atualizado', leituraAssunto.nome === `${nomeAssunto} editado`);

  const questao = {
    enunciado: `Questao Homologacao ${marker}`, tipo: 1, dificuldade: 'FACIL',
    respostaCorreta: 'Brasília', serie, assunto, professor: professor.id,
    alternativasErradas: [{ texto: 'Rio de Janeiro' }, { texto: 'Salvador' }, { texto: 'Goiânia' }]
  };
  await request('Cadastro de questão objetiva', '/api/perguntas', {
    method: 'POST', authorized: true, body: multipart(questao)
  });
  const { data: lista } = await request('Listagem de questões do professor', '/api/perguntas', { authorized: true });
  const registro = (Array.isArray(lista) ? lista : lista.content).find(x => x.enunciado === questao.enunciado);
  verify('Questão consta na listagem', Number.isInteger(registro?.id));
  const { data: leitura } = await request('Consulta individual da questão', `/api/perguntas/${registro.id}`, { authorized: true });
  verify('Alternativas vinculadas à questão', leitura.alternativasErradas.length === 3);
  await request('Edição da questão', '/api/perguntas', {
    method: 'PUT', authorized: true,
    body: { id: registro.id, tipo: 1, enunciado: `${questao.enunciado} editada`, nivel: 'FACIL', serie, assunto }
  });

  const prova = { totalQuestoes: 1, facil: 1, medio: 0, dificil: 0, nota: 10, serie, disciplina, assunto: [assunto] };
  const { data: geracao } = await request('Montagem da prova', '/api/prova/gerar', {
    method: 'POST', authorized: true, body: prova
  });
  verify('Montagem selecionou a questão editada', geracao.length === 1 && geracao[0].id === registro.id && geracao[0].enunciado.endsWith('editada'));
  const { data: pdf, response } = await request('Exportação da prova', '/api/prova/avaliacao/pdf', {
    method: 'POST', authorized: true, body: prova, format: 'bytes'
  });
  verify('PDF válido no cabeçalho', response.headers.get('content-type')?.includes('application/pdf') && pdf.subarray(0, 5).toString() === '%PDF-');

  await request('Exclusão da questão de teste', `/api/perguntas/${registro.id}`, { method: 'DELETE', authorized: true });
  await request('Exclusão do assunto de teste', `/api/assunto/${assunto}`, { method: 'DELETE', authorized: true });
}

console.log(`Homologação local ${marker}. O roteiro pode deixar cadastros de teste na base local.`);
main().catch(error => {
  console.error('FALHA |', error.message);
  process.exitCode = 1;
});
