
const {createServer} = require('node:http');
const {spawn} = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const WebSocket = require('ws');
const {once} = require('node:events');
const root = path.resolve('dist/model-app/browser');
const scratch = path.resolve('.angular');
const series = [{id:1,nome:'9º ano do Ensino Fundamental'}];
const assuntos = [{id:1,nome:'Interpretação de texto'}];
const disciplina = [{codigo:1,descricao:'Língua Portuguesa',assuntos}];
const escolas = [{id:1,nome:'Escola Horizonte',email:'escola@example.test',estado:'Distrito Federal'}];
const questao = {id:1,enunciado:'Que efeito o narrador cria ao mudar o ponto de vista?',tipo:'Múltipla escolha',respostaCorreta:'Aproxima o leitor da personagem',alternativasErradas:[],serie:series[0],assunto:assuntos[0],professor:{nome:'Ana Ribeiro'},dataCriacao:'2026-11-20'};
const fixture = {'serie':series,'serie/professor':series,'assunto':assuntos,'perguntas':[questao],'perguntas/1':questao,'disciplina':disciplina,'disciplina/professor':disciplina,'escola':escolas,'escola/1':escolas[0]};
const mime = {'.js':'text/javascript','.css':'text/css','.html':'text/html','.ico':'image/x-icon','.woff2':'font/woff2','.woff':'font/woff','.svg':'image/svg+xml'};
const server = createServer((req,res) => {
 const url = new URL(req.url,'http://localhost');
 if (url.pathname.startsWith('/api/')) {
  res.setHeader('Content-Type','application/json');
  res.end(JSON.stringify(fixture[url.pathname.slice(5)] ?? []));
  return;
 }
 let file = path.join(root,decodeURIComponent(url.pathname));
 if (url.pathname === '/' || !fs.existsSync(file) || fs.statSync(file).isDirectory()) file = path.join(root,'index.csr.html');
 res.setHeader('Content-Type',mime[path.extname(file)] ?? 'application/octet-stream');
 fs.createReadStream(file).pipe(res);
});
server.listen(4173,'127.0.0.1',()=>console.log('http://127.0.0.1:4173'));