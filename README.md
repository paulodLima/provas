# Prova Fácil — ambiente local

Na pasta que contém `prova-facil` e `prova-facil-app`, com o Docker Desktop iniciado em modo Linux, execute:

```powershell
docker compose up --build -d --wait
```

Acesse [http://localhost:8080](http://localhost:8080). O Angular e a API usam o mesmo endereço. O PostgreSQL fica na rede interna do Compose e conserva os dados no volume `postgres-data`.

Para configurar outra porta no PowerShell, defina `$env:PROVA_PORT = '8081'` antes de subir. `PROVA_DB_PASSWORD` define a senha do PostgreSQL na inicialização de um volume novo. A senha padrão é para uso local.

O perfil Docker registra os e-mails de criação e recuperação de senha no log local do backend. Para abrir o link após o cadastro, consulte `docker compose logs backend`.

O backend gera uma chave JWT temporária a cada inicialização. Defina `JWT_SECRET` com uma chave de pelo menos 64 bytes se precisar manter os tokens válidos após reiniciar.

## Homologação

Com os serviços saudáveis, rode o teste de integração com Node.js 20 ou mais recente:

```powershell
node docker/smoke.mjs
```

Se alterou a porta, passe o endereço, por exemplo `node docker/smoke.mjs http://localhost:8081`. O teste usa o frontend e a API pelo mesmo endereço, consulta o log do backend para ativação e redefinição de senha e pode deixar cadastros de teste no banco local.

## Perfis e acesso

| Perfil | Permissões |
| --- | --- |
| Administrador | Gerencia escolas, professores e o catálogo global de séries. Só pode excluir uma escola sem professores vinculados. |
| Escola | Consulta e edita os próprios dados e cadastra, consulta, edita ou exclui professores vinculados à própria escola. |
| Professor | Acessa suas próprias questões, alternativas e assuntos, atualiza seus vínculos com as séries do catálogo e gera suas provas. |

O cadastro inicial de uma escola pode ser feito na tela de login. A criação de contas de professor fica no menu **Escola → Cadastrar professor**. Os catálogos públicos retornam somente os dados de referência de séries e disciplinas. Assuntos antigos sem autor ficam disponíveis somente para o professor que já os usa em uma questão, em modo de leitura.

Após atualizar o backend, entre novamente para renovar a sessão. Links de senha emitidos pela versão anterior podem ser renovados em **Esqueceu a senha?**. Para testar a autorização no PowerShell, execute na pasta `prova-facil`:

```powershell
.\gradlew.bat test --tests '*AutorizacaoApiTest'
```

## Links de senha

Os links de primeiro acesso e recuperação vencem em 10 minutos. Emitir um novo link substitui o anterior. A definição da senha consome o link, e quem precisar de outro pode usar **Esqueceu a senha?** na tela de login. Links de senha emitidos antes desta mudança precisam ser solicitados novamente.

## Credenciais históricas

O histórico do backend contém versões com a senha do PostgreSQL, a credencial SMTP do Gmail e a chave JWT. Na implantação que usa essas credenciais, substitua a senha do banco na instância PostgreSQL, revogue a credencial SMTP no Google e publique uma nova chave JWT. Configure os novos valores em `SPRING_DATASOURCE_PASSWORD`, `SPRING_MAIL_PASSWORD` e `JWT_SECRET` no gerenciador de segredos da implantação. Trocar a chave JWT encerra as sessões emitidas com a chave anterior.

## Operação local

```powershell
docker compose ps
docker compose logs -f backend
docker compose down
```

O último comando para o ambiente e preserva os dados do PostgreSQL.
