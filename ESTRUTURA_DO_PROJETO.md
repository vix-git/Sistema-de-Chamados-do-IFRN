# Estrutura do Sistema de Chamados do IFRN

O repositório contém a API REST em Java da versão 2. O [README](README.md) explica como executar, autenticar e usar as rotas. O [guia da entrevista](docs/GUIA_ENTREVISTA.md) indica métodos para estudar e propõe uma demonstração.

## Árvore de pastas

```text
.
├── docs/GUIA_ENTREVISTA.md
├── src/
│   ├── main/java/br/edu/ifrn/chamados/
│   │   ├── SistemaChamadosIfrnApplication.java
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── exception/
│   │   ├── mapper/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── security/
│   │   ├── service/
│   │   └── specification/
│   ├── main/resources/
│   │   ├── application.properties
│   │   └── db/migration/
│   └── test/java/br/edu/ifrn/chamados/
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── requests.http
└── Sistema de Chamados IFRN.insomnia.yaml
```

## Rotas e pontos de entrada

| Grupo | Entradas da API | Arquivo |
| --- | --- | --- |
| Autenticação | Registro e login públicos em `/auth/registrar` e `/auth/login` | `AuthController.java` |
| Setores | Criação, consulta, atualização e exclusão em `/setores` e `/setores/{id}` | `SetorController.java` |
| Categorias | Criação, consulta, atualização e exclusão em `/categorias` e `/categorias/{id}`. Listagem em `/setores/{id}/categorias` | `CategoriaController.java` |
| Usuários | Cadastro de técnicos, consultas, atualização parcial e `PATCH /usuarios/{id}/desativar` | `UsuarioController.java` |
| Chamados | Abertura, consultas, atribuição, resolução, cancelamento, interações e `GET /usuarios/{id}/chamados` | `ChamadoController.java` |

O [README](README.md#endpoints-e-perfis) enumera os métodos HTTP, permissões e códigos de sucesso.

## Arquivos Java por camada

| Pasta | Arquivos e responsabilidades |
| --- | --- |
| Raiz do pacote | `SistemaChamadosIfrnApplication.java` inicializa a aplicação pelo método `main`. |
| `config/` | `SecurityConfig.java` define a cadeia stateless, autorização por URL, autenticação e BCrypt. `PaginacaoConfiguracao.java` define limites e valida parâmetros. `AdministradorInicial.java` cria o ADMIN local se ainda não existir. |
| `controller/` | Os cinco controllers recebem entradas HTTP, validam o contrato, chamam os serviços e respondem com DTOs. As rotas protegidas de usuário e chamado obtêm o principal com `@AuthenticationPrincipal`. |
| `service/` | `AuthService.java` autentica e emite token. `UsuarioService.java` registra solicitantes, mantém técnicos e controla acesso a cadastros. `SetorService.java` trata siglas e exclusão. `CategoriaService.java` trata setor, listagens e integridade dos vínculos. `ChamadoService.java` aplica visibilidade, transições, atribuição e interações. |
| `repository/` | `SetorRepository.java` verifica siglas, `CategoriaRepository.java` verifica vínculos e bloqueia a categoria durante edições, `UsuarioRepository.java` consulta e-mail, setor e usuário para atualizações, `ChamadoRepository.java` consulta vínculos e bloqueia o chamado para alterações e `InteracaoRepository.java` busca o histórico com seus autores. |
| `specification/` | `SetorSpecifications.java`, `CategoriaSpecifications.java` e `UsuarioSpecifications.java` aplicam filtros dos cadastros. `ChamadoSpecifications.java` combina filtros e restringe os chamados visíveis conforme o perfil. |
| `model/` | `Setor.java` agrupa categorias e técnicos · `Categoria.java` classifica chamados · `Usuario.java` representa o usuário e implementa `UserDetails` · `Chamado.java` guarda o atendimento · `Interacao.java` mapeia as mensagens. `PrioridadeChamado.java`, `StatusChamado.java` e `TipoUsuario.java` definem os enums do domínio. |
| `mapper/` | `SetorMapper.java`, `CategoriaMapper.java`, `UsuarioMapper.java`, `ChamadoMapper.java` e `InteracaoMapper.java` convertem entidades e contratos por meio do MapStruct. `TextoMapper.java` fornece a limpeza de texto e a normalização de e-mail e sigla. |
| `security/` | `CustomUserDetailsService.java` carrega identidades por e-mail. `Senhas.java` valida o limite da senha e codifica com BCrypt. `JwtService.java` assina e valida tokens. `JwtAuthenticationFilter.java` recarrega o usuário e preenche o contexto. `RestSecurityHandler.java` responde erros 401 e 403 em JSON. |
| `exception/` | `TratadorGlobalDeExcecoes.java` centraliza erros dos controllers e cria `ErroRespostaDTO.java`. `ParametroInvalidoException.java`, `RecursoNaoEncontradoException.java`, `RegraNegocioException.java` e `EmailDuplicadoException.java` representam falhas de entrada, recurso e negócio. |

### Contratos em `dto/`

| Arquivos | Função |
| --- | --- |
| `SetorRequest.java`, `SetorResponse.java` | Corpo de cadastro e representação do setor. |
| `CategoriaRequest.java`, `CategoriaResponse.java` | Recebe nome, descrição e setor. Retorna a identificação achatada do setor. |
| `UsuarioRequest.java`, `UsuarioResponse.java` | Atualização parcial de técnico e resposta pública do cadastro. |
| `RegistroRequest.java`, `TecnicoRequest.java` | Entradas distintas para registro público e cadastro administrativo, com perfil atribuído pelo service. |
| `LoginRequest.java`, `LoginResponse.java` | Recebe e-mail e senha e retorna o token e o tipo do cabeçalho. |
| `ChamadoRequest.java`, `ChamadoResponse.java`, `ChamadoDetalheRespostaDTO.java` | Abertura, resumo e detalhe do chamado. O detalhe também oferece descrição, solução e histórico. |
| `ResolverChamadoRequest.java` | Recebe a solução e identifica o técnico pelo principal autenticado. |
| `InteracaoRequest.java`, `InteracaoResponse.java` | Recebe o texto e retorna a mensagem com data e identificação do autor. |
| `PaginaRespostaDTO.java` | Formato JSON de lista paginada com itens, posição, tamanho e totais. |

Assumir e cancelar recebem apenas o ID do chamado na rota. Nenhum controller usa entidade JPA como corpo de entrada ou resposta. O parâmetro `@AuthenticationPrincipal Usuario` é preenchido pelo Spring Security.

## Configuração, banco e testes

| Arquivo | Função |
| --- | --- |
| [pom.xml](pom.xml) | Dependências, Java 21, processador MapStruct e empacotamento Maven. |
| [Dockerfile](Dockerfile) e [docker-compose.yml](docker-compose.yml) | Build em Maven, execução com JRE 21 e orquestração da API com PostgreSQL. |
| [.env.example](.env.example), [.gitignore](.gitignore) e [.dockerignore](.dockerignore) | Exemplo de configuração local e exclusão de arquivos privados ou gerados dos contextos de versionamento e build. |
| [application.properties](src/main/resources/application.properties) | Conexão por ambiente, JPA, Flyway, configuração de JWT, seed e serialização. |
| [V1__criar_tabelas.sql](src/main/resources/db/migration/V1__criar_tabelas.sql) | Criação das cinco tabelas, índices, chaves e restrições. |
| [V2__inserir_dados_iniciais.sql](src/main/resources/db/migration/V2__inserir_dados_iniciais.sql) | Cadastro dos setores, categorias e usuários fictícios da V1. |
| [V3__adicionar_credenciais_e_perfil_admin.sql](src/main/resources/db/migration/V3__adicionar_credenciais_e_perfil_admin.sql) | Adiciona hash, estado ativo e perfil ADMIN, preservando os vínculos anteriores. |
| [ChamadoServiceTest.java](src/test/java/br/edu/ifrn/chamados/ChamadoServiceTest.java) | Usa Mockito para verificar os valores definidos na abertura. |
| [MappersTest.java](src/test/java/br/edu/ifrn/chamados/MappersTest.java) | Verifica conversões, listas, achatamento e campos preservados no update. |
| [JwtServiceTest.java](src/test/java/br/edu/ifrn/chamados/JwtServiceTest.java) | Verifica claims, expiração e rejeição de assinatura por outra chave. |
| [ApiPostgresTest.java](src/test/java/br/edu/ifrn/chamados/ApiPostgresTest.java) | Inicia API e PostgreSQL real em portas aleatórias e verifica autenticação, permissões, cadastros, ciclo do chamado, concorrência e evolução do banco. |
| [requests.http](requests.http) e [coleção Insomnia](<Sistema de Chamados IFRN.insomnia.yaml>) | Requisições de demonstração. A coleção inclui ambiente local, captura de tokens e IDs e verificações das respostas. |

## Da requisição ao banco

1. `JwtAuthenticationFilter.doFilterInternal` valida o token, consulta o usuário e carrega o principal. A cadeia verifica a permissão da rota.
2. `ChamadoController.abrir` recebe o DTO validado e encaminha a identidade autenticada.
3. `ChamadoService.abrir` define os dados controlados pela aplicação, resolve a categoria, grava o chamado e retorna o resumo convertido por `ChamadoMapper`.
4. `ChamadoService.listar` combina a Specification do perfil com os filtros antes de paginar. A consulta de detalhe verifica a visibilidade e carrega o histórico.

## Situação após a implementação

A auditoria do commit da V1 apontou 17/50 como base anterior. A versão atual adiciona os mecanismos cobrados na V2. A estimativa a seguir cobre apenas o projeto.

| Critério oficial | Máximo | Status | Pontos estimados | Evidência no código e teste executado | Divergência observada |
| --- | ---: | --- | ---: | --- | --- |
| Requisitos da V1 | 10 | PARCIAL | 9 | `ChamadoService` preserva abertura, atribuição, resolução, cancelamento e interações. `ApiPostgresTest` verifica ciclo, validação, paginação e PostgreSQL. | Os filtros dinâmicos usam Specifications. O PDF da V1 menciona métodos derivados ou `@Query`. |
| DTOs e MapStruct | 12 | ATENDIDO | 12 | Cinco mappers gerados. `MappersTest` verifica listas, achatamento, ida e volta e campos preservados pelo `@MappingTarget`. | — |
| Autenticação JWT | 12 | ATENDIDO | 12 | `AuthController`, `SecurityConfig`, `JwtService` e `JwtAuthenticationFilter`. Testes verificam registro, login, BCrypt, assinatura, expiração e desativação. | — |
| Autorização | 8 | ATENDIDO | 8 | `ChamadoSpecifications.visivelPara` e os serviços restringem perfil, proprietário e setor. Testes verificam 401, 403 e que os totais respeitam o escopo. | — |
| Docker, README e coleção | 8 | ATENDIDO | 8 | Compose executado sem `.env`. O Inso CLI executou a coleção completa. | — |
| **Total do projeto** | **50** | **PARCIAL** | **49** | Estimativa baseada nos pesos do enunciado. A entrevista é avaliada separadamente pelo professor. | — |

### Validação final em 16/12/2026

- `mvn -B -o clean verify` compilou a API, gerou os cinco mappers e passou em 11 testes, incluindo a API real com PostgreSQL em Testcontainers. A migração de um esquema existente da V1 também foi verificada.
- `docker compose up` executado em uma cópia sem `.env` construiu a imagem, iniciou o banco e aplicou as três migrations.
- O Inso CLI 13.5.0 executou as 61 requisições da coleção Insomnia e confirmou 177 verificações, com zero falhas.
- Após reiniciar os contêineres, o chamado e suas interações continuaram disponíveis. O seed preservou a credencial do ADMIN e o token emitido antes do reinício foi rejeitado, conforme o comportamento da chave local efêmera.

### Sugestões de commits

- `feat: migra contas e adiciona DTOs com MapStruct`
- `feat: implementa autenticação JWT e autorização por recurso`
- `test: verifica regras, segurança e migrations no PostgreSQL`
- `docs: documenta a V2 e adiciona a coleção de demonstração`
