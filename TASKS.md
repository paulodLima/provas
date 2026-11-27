# Prova Fácil — pendências e melhorias

## P0 — Homologação do fluxo principal

- [ ] **PF-01 · Executar o fluxo completo em Docker.** Subir frontend, API e PostgreSQL com volume novo. Cadastrar escola, definir a senha pelo link do log, cadastrar professor vinculado à escola, entrar e testar recuperação de senha. Criar, consultar, editar e excluir série, assunto e questão. Gerar um PDF e repetir a subida com o mesmo volume para verificar persistência. **Aceite:** todos os passos passam com dados de teste e os resultados ficam registrados.
- [ ] **PF-02 · Aplicar autorização e isolamento por perfil e escola.** Definir quem pode administrar escolas e professores. Validar na API o perfil e a propriedade de escolas, questões, séries e assuntos, inclusive nas operações de edição e exclusão. **Aceite:** dois professores e duas escolas têm acesso somente aos registros permitidos, verificado por testes de autorização. **Depende de:** PF-01 para o teste ponta a ponta.
- [ ] **PF-03 · Fazer o sorteio respeitar o total e a dificuldade.** Somar as cotas sobre o conjunto de assuntos selecionados. Validar no backend a disciplina, a série e as cotas. Informar quando o banco tiver menos questões elegíveis do que o pedido. **Aceite:** uma prova com vários assuntos tem exatamente o total solicitado, sem duplicações ou redução silenciosa.
- [ ] **PF-11 · Separar tokens de acesso e redefinição.** Dar ao token de redefinição finalidade própria, prazo curto e uso único. Rever as credenciais antigas do repositório e rotacionar as que continuarem ativas. **Aceite:** cada tipo de token é aceito apenas no fluxo correspondente e um link usado não pode ser reutilizado.

## P1 — Funcionalidades do professor e da escola

- [ ] **PF-04 · Cadastrar texto-base com questões vinculadas.** Permitir cadastrar o texto uma vez, vincular e ordenar suas questões e editar o bloco como professor responsável. **Aceite:** cadastrar um texto com três questões, reabrir e alterar a ordem. Questões avulsas continuam disponíveis.
- [ ] **PF-05 · Sortear e imprimir blocos de questões.** Considerar o bloco inteiro no sorteio e contar suas questões nas cotas. Exibir o texto uma vez, imediatamente antes das questões vinculadas, com numeração contínua. **Aceite:** um bloco com três questões ocupa três vagas no total, mantém a ordem interna e aparece junto no PDF. **Depende de:** PF-03 e PF-04.
- [ ] **PF-06 · Completar a gestão de professores pela escola.** Criar uma tela própria para listar professores vinculados, editar vínculos e gerir acesso. Corrigir o destino do item Professor no menu. **Aceite:** uma escola administra seus próprios professores com permissões verificadas pela API. **Depende de:** PF-02.
- [ ] **PF-07 · Salvar as versões das provas geradas.** Persistir seleção, ordenação, alternativas embaralhadas e gabarito da versão no momento da geração. **Aceite:** reabrir uma prova recupera a mesma ordem e gabarito, mesmo após novas gerações. **Depende de:** PF-03 e PF-05 para cobrir blocos de texto-base.

## P2 — Qualidade e operação

- [ ] **PF-08 · Automatizar testes e builds.** Cobrir cadastro, autenticação, permissões, questões, sorteio e PDF em CI. Incluir o build do Angular e um teste do Compose com PostgreSQL novo.
- [ ] **PF-09 · Versionar o esquema e os dados de referência.** Introduzir migrações versionadas para a criação e evolução das tabelas, disciplinas e séries iniciais. **Aceite:** banco vazio e banco existente chegam ao mesmo esquema na atualização.
- [ ] **PF-10 · Restaurar paginação no banco de questões.** Definir um contrato paginado e implementar filtro no servidor, com ordenação estável. **Aceite:** navegar e pesquisar em um banco com várias páginas retorna registros e totais coerentes.

A correção de provas fica para uma etapa posterior.
