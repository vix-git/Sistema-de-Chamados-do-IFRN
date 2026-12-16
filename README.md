# Sistema de Chamados do IFRN

API REST acadêmica da disciplina de Desenvolvimento de Sistemas Corporativos do IFRN, Campus Pau dos Ferros. Solicitantes abrem e acompanham pedidos de suporte, técnicos atendem os chamados de seus setores e administradores mantêm os cadastros.

## Executar

Com o Docker e o Compose disponíveis, execute na raiz do projeto.

```bash
docker compose up
```

A API fica em `http://localhost:8080`. O Compose constrói a imagem, inicia o PostgreSQL e aguarda o healthcheck antes de iniciar a API. O arquivo `.env` é opcional. O ambiente padrão é local e publica as portas apenas na interface de loopback.

| Credencial do administrador local | Valor |
| --- | --- |
| E-mail | `admin@ifrn.edu.br` |
| Senha | `Admin123!` |

O seed cria o administrador quando o e-mail configurado ainda não existe. A senha é armazenada com BCrypt. Reiniciar com o mesmo e-mail preserva a senha já cadastrada. Para configurar a credencial inicial, defina `ADMIN_EMAIL` e `ADMIN_PASSWORD` antes de iniciar o banco de demonstração.

### Configuração do ambiente

| Variável do Compose | Finalidade | Padrão local |
| --- | --- | --- |
| `API_PORT` | Porta publicada da API | 8080 |
| `POSTGRES_PORT` | Porta publicada do PostgreSQL | 5432 |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Banco, usuário e senha de desenvolvimento | `chamados_ifrn`, `postgres`, `postgres` |
| `JWT_SECRET` | Chave HS256 em Base64 com pelo menos 32 bytes decodificados | Chave aleatória em memória |
| `JWT_EXPIRATION` | Duração do token em segundos | 3600 |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Credencial inicial do seed | Valores da tabela anterior |

Com `JWT_SECRET` vazio, cada inicialização da API gera uma chave com `SecureRandom`. Tokens anteriores deixam de ser válidos nesse caso. Uma chave estável fornecida pelo ambiente permite reutilizar tokens ainda válidos após um reinício. Ao executar pelo Maven, configure `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` para um PostgreSQL acessível.

## Arquitetura e domínio

Java 21, Spring Boot 4, Spring MVC, Bean Validation, Spring Data JPA, MapStruct, Spring Security, PostgreSQL, Flyway e Docker. O [guia de estrutura](ESTRUTURA_DO_PROJETO.md) apresenta as funções dos arquivos. O [guia da entrevista](docs/GUIA_ENTREVISTA.md) relaciona conceitos aos métodos do projeto.

- `controller` recebe DTOs, valida a entrada e define o contrato HTTP.
- `service` controla regras de negócio, transações e permissões sobre recursos.
- `repository` acessa o banco e `specification` combina filtros com o escopo permitido.
- `model` mapeia as entidades JPA. `mapper` converte DTOs e entidades via MapStruct.
- `security` valida credenciais e JWT. `config` configura a cadeia stateless, paginação e seed. `exception` padroniza as respostas de erro.

Cada setor tem categorias e técnicos. O chamado pertence a uma categoria e a um solicitante, pode ter um técnico atribuído e reúne interações de seus participantes. O setor do chamado é o setor da categoria. Todos os enums são persistidos como texto.

### Regras preservadas

O chamado nasce `ABERTO`, com data de abertura definida pelo sistema e prioridade `MEDIA` se omitida. As prioridades aceitas são `BAIXA`, `MEDIA` e `ALTA`.

```text
ABERTO → EM_ATENDIMENTO → RESOLVIDO
ABERTO → CANCELADO
```

- O solicitante abre chamados e pode cancelar os próprios enquanto estiverem abertos. O cancelamento foi preservado por ser obrigatório na V1.
- Apenas um técnico do setor responsável pode assumir o chamado aberto. A atribuição usa bloqueio de linha. O técnico atribuído resolve o atendimento com solução obrigatória e data de fechamento.
- Somente o solicitante dono e o técnico atribuído registram interações. Chamados resolvidos ou cancelados ficam fechados para alterações e novas interações.
- Setores e categorias com chamados vinculados ficam protegidos contra exclusão. Técnicos e categorias com chamados vinculados ficam protegidos contra transferência de setor.
- Solicitantes veem os próprios chamados. Técnicos veem chamados do próprio setor. O administrador consulta todos, mantém os cadastros e pode desativar técnicos. A leitura de setores e categorias está disponível aos três perfis autenticados para viabilizar a abertura e o atendimento.
- A edição de técnico por `PUT` aceita atualizações parciais e preserva campos omitidos. O serviço define perfil, estado ativo e relacionamentos. Os DTOs de resposta omitem senha e hash.

## Autenticação e exemplo de fluxo

O registro público sempre cria um solicitante. Para cadastrar um técnico, autentique-se como administrador e envie `nome`, `email`, `senha`, `matricula` e `setorId` para `POST /usuarios`.

```http
POST /auth/registrar
Content-Type: application/json

{"nome":"Aluno Teste","email":"aluno@example.test","senha":"SenhaLocal123!","matricula":"20260001"}
```

```http
POST /auth/login
Content-Type: application/json

{"email":"aluno@example.test","senha":"SenhaLocal123!"}
```

A resposta de login segue o formato `{"token":"<token>","tipo":"Bearer"}`. Envie `Authorization: Bearer <token>` nas rotas protegidas.

```http
POST /chamados
Authorization: Bearer <token-do-solicitante>
Content-Type: application/json

{"titulo":"Wi-Fi instável","descricao":"Laboratório sem acesso","local":"Lab 01","categoriaId":2}
```

O técnico usa `PATCH /chamados/{id}/assumir` sem corpo. Para interagir, envie `{"texto":"Diagnóstico registrado."}` a `POST /chamados/{id}/interacoes`. Para resolver, envie `{"solucao":"Rede restabelecida."}` a `PATCH /chamados/{id}/resolver`. O solicitante pode usar `PATCH /chamados/{id}/cancelar` sem corpo. A identidade de quem executa cada ação vem do JWT validado e do usuário atual do banco.

## Endpoints e perfis

| Método e rota | Acesso | Sucesso |
| --- | --- | --- |
| `POST /auth/registrar` | Público | 201 |
| `POST /auth/login` | Público | 200 |
| `POST /setores` | ADMIN | 201 |
| `GET /setores`, `GET /setores/{id}`, `GET /setores/{id}/categorias` | Autenticado | 200 |
| `PUT /setores/{id}` | ADMIN | 200 |
| `DELETE /setores/{id}` | ADMIN | 204 |
| `POST /categorias` | ADMIN | 201 |
| `GET /categorias`, `GET /categorias/{id}` | Autenticado | 200 |
| `PUT /categorias/{id}` | ADMIN | 200 |
| `DELETE /categorias/{id}` | ADMIN | 204 |
| `POST /usuarios` | ADMIN, cadastro de técnico | 201 |
| `GET /usuarios` | ADMIN | 200 |
| `GET /usuarios/{id}`, `GET /usuarios/{id}/chamados` | ADMIN ou o próprio usuário, com escopo por perfil | 200 |
| `PUT /usuarios/{id}`, `PATCH /usuarios/{id}/desativar` | ADMIN, gestão de técnico | 200 |
| `POST /chamados` | SOLICITANTE | 201 |
| `GET /chamados`, `GET /chamados/{id}` | Autenticado, com escopo por perfil | 200 |
| `PATCH /chamados/{id}/assumir`, `PATCH /chamados/{id}/resolver` | TECNICO do setor, sujeito às regras do chamado | 200 |
| `PATCH /chamados/{id}/cancelar` | SOLICITANTE dono do recurso | 200 |
| `POST /chamados/{id}/interacoes` | SOLICITANTE dono ou TECNICO atribuído | 201 |

### Paginação e filtros

Use `page=0`, `size=10` e `sort=atributo,asc` ou `sort=atributo,desc`. O tamanho máximo é 50. A resposta contém `content`, `number`, `size`, `totalElements` e `totalPages`.

| Rota | Filtros opcionais e combináveis |
| --- | --- |
| `GET /setores` | `nome` |
| `GET /setores/{id}/categorias` | `nome` |
| `GET /categorias` | `nome`, `setorId` |
| `GET /usuarios` | `nome`, `tipo`, `setorId` |
| `GET /usuarios/{id}/chamados` | `status` |
| `GET /chamados` | `status`, `prioridade`, `setorId`, `categoriaId`, `solicitanteId`, `tecnicoId`, `dataInicio`, `dataFim` |

As datas usam ISO 8601 local, como `2026-12-16T00:00:00`. O período filtra a data de abertura com limites inclusivos. O escopo do usuário é aplicado na consulta antes de calcular os registros e os totais.

| HTTP | Significado |
| --- | --- |
| 400 | Entrada ou parâmetros inválidos. |
| 401 | Credenciais inválidas, token ausente, inválido ou vencido, ou usuário desativado. |
| 403 | Usuário autenticado sem permissão para o recurso ou ação. |
| 404 | Recurso inexistente. |
| 409 | Conflito de unicidade ou de regra de negócio. |

Exemplo de resposta de erro.

```json
{"timestamp":"2026-12-16T10:00:00","status":403,"mensagem":"Você não possui permissão para acessar este recurso.","caminho":"/chamados/1"}
```

## Flyway e contas da versão 1

As migrations estão em `src/main/resources/db/migration/`. A V1 do Flyway cria as tabelas. A V2 carrega dois setores, quatro categorias e quatro usuários fictícios. A V3 acrescenta credenciais, estado ativo e perfil de administrador.

O Flyway grava as versões e seus checksums em `flyway_schema_history`. Uma mudança no arquivo já aplicado pode causar erro de validação no próximo início. Faça correções em uma nova migration para que a atualização seja revisável e repetível. O Flyway aplica as mudanças no esquema e `ddl-auto=validate` apenas verifica a compatibilidade com as entidades. `ddl-auto=update` pode alterar o esquema durante a inicialização sem o histórico explícito das migrations.

As contas legadas ficam inativas, preservando chamados, interações e vínculos, pois a V1 não tinha senhas. Para preservar a mesma identidade, a recuperação exige que um operador autorizado confirme a titularidade e atribua um hash BCrypt individual à conta legada antes de ativá-la no banco, em uma operação administrativa controlada. Para a demonstração local use novas contas cadastradas via API. O seed do administrador atende apenas ao e-mail configurado. Um e-mail já cadastrado sob outro perfil permanece com seu perfil original.

## Testes e demonstração

```bash
mvn clean verify
```

A suíte usa JUnit 5, Mockito e Testcontainers. É necessário Java 21, Maven e Docker acessível no ambiente de testes. Os testes de integração sobem PostgreSQL real, iniciam a API em uma porta aleatória e cobrem as migrations, o ciclo do chamado e os fluxos autenticados.

No Insomnia, use **Import → File** e selecione [Sistema de Chamados IFRN.insomnia.yaml](<Sistema de Chamados IFRN.insomnia.yaml>). Selecione o ambiente **Local** e use o Collection Runner para executar a pasta **Demonstração da entrevista** em ordem. Os scripts capturam tokens e IDs, e os e-mails fictícios variam a cada execução. A coleção completa também verifica administração, desativação, regras, filtros e casos 400, 401, 403 e 409.

Com o Inso CLI, execute a coleção completa contra a API em execução.

```bash
inso --ci --workingDir 'Sistema de Chamados IFRN.insomnia.yaml' run collection 'Sistema de Chamados IFRN' --env Local --bail
```

O [requests.http](requests.http) contém o fluxo básico para o IntelliJ HTTP Client. Em editores sem suporte aos scripts desse formato, copie os tokens e IDs das respostas para as variáveis indicadas.
