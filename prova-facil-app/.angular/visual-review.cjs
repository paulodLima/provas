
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
const sleep = ms => new Promise(r=>setTimeout(r,ms));
async function main(){
 server.listen(4173,'127.0.0.1');
 await once(server,'listening');
 const chrome = spawn('C:/Program Files/Google/Chrome/Application/chrome.exe',[
  '--headless=new','--no-sandbox','--disable-gpu','--no-first-run','--disable-background-networking','--remote-debugging-port=9229',
  '--user-data-dir='+path.join(scratch,'visual-browser-'+process.pid),'about:blank'
 ], {stdio:'ignore',windowsHide:true});
 let socket;
 try {
  let pages;
  for(let i=0;i<30;i++){try{pages=await (await fetch('http://127.0.0.1:9229/json/list')).json();break;}catch{await sleep(200);}}
  if(!pages) throw Error('Chrome DevTools indisponível');
  socket = new WebSocket(pages[0].webSocketDebuggerUrl);
  await once(socket,'open');
  let id=0;
  const pending = new Map();
  let errors=[];
  socket.on('message',bytes=>{
   const m=JSON.parse(bytes);
   if(m.id && pending.has(m.id)){const {resolve,reject}=pending.get(m.id); pending.delete(m.id); m.error ? reject(Error(m.error.message)) : resolve(m.result);}
   if(m.method==='Runtime.exceptionThrown')errors.push(m.params.exceptionDetails.exception?.description ?? m.params.exceptionDetails.text);
  });
  function call(method,params={}){return new Promise((resolve,reject)=>{pending.set(++id,{resolve,reject});socket.send(JSON.stringify({id,method,params}));});}
  await call('Page.enable'); await call('Runtime.enable');
  const serverUrl='http://127.0.0.1:4173';
  const scenarios=[
    ['/auth/login','Entrar'],['/auth/criar-conta','Criar conta de professor'],['/auth/criar-escola','Cadastrar escola'],['/auth/reset/demo','Definir senha'],['/auth/access','Acesso restrito'],['/auth/error','Não foi possível abrir a página'],
    ['/inicio','Início'],['/inicio/perguntas','Banco de questões'],['/inicio/perguntas/novo','Nova questão'],['/inicio/perguntas/1','Editar questão'],['/inicio/serie','Séries'],['/inicio/serie/cadastro','Vincular séries'],['/inicio/assunto','Assuntos'],['/inicio/assunto/cadastro','Dados do assunto'],['/inicio/prova','Gerar prova'],['/inicio/escola/1','Dados da escola'],['/inicio/gabarito','Ler gabarito']
  ];
  await call('Page.addScriptToEvaluateOnNewDocument',{source:"localStorage.setItem('jwt_token','visual-only'); localStorage.setItem('user_roles','[\"USER\",\"ESCOLA\"]');localStorage.setItem('user_id','1');localStorage.setItem('user_name','Ana Ribeiro');"});
  let failed=0;
  for(const width of [1440,390,320]){
   await call('Emulation.setDeviceMetricsOverride',{width,height:900,deviceScaleFactor:1,mobile:width<500});
   const paths = width===320 ? scenarios.filter(([route])=>['/auth/login','/inicio/perguntas','/inicio/perguntas/novo','/inicio/escola/1','/inicio/prova'].includes(route)) : scenarios;
   for(const [route,expected] of paths){
    errors=[];
    await call('Page.navigate',{url:serverUrl+route}); let report={};
    for(let i=0;i<30;i++){
     await sleep(90);
     const result=await call('Runtime.evaluate',{returnByValue:true,expression:"(()=>({path:location.pathname,heading:document.querySelector('h1')?.textContent.trim(),viewport:innerWidth,width:document.documentElement.scrollWidth, buttons:document.querySelectorAll('button').length}))()"});
     report=result.result.value ?? {};
     if(report.heading===expected && report.path===route)break;
    }
    const ok=report.heading===expected && report.path===route && report.width <= report.viewport + 1 && errors.length===0;
    console.log(ok?'OK':'FALHA',width,route,JSON.stringify(report),errors[0]??'');
    if(!ok)failed++;
    if(width!==320 && ['/auth/login','/inicio/perguntas/novo','/inicio/perguntas','/inicio/prova'].includes(route)){
     const {data}=await call('Page.captureScreenshot',{format:'png'});
     fs.writeFileSync(path.join(scratch,'visual-'+width+route.replaceAll('/','-')+'.png'),Buffer.from(data,'base64'));
    }
   }
  }
  if(failed)process.exitCode=1;
 }finally{socket?.close();chrome.kill();server.close();}
}
main().catch(e=>{console.error(e);process.exitCode=1;server.close();});
