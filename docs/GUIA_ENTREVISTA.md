# Guia da entrevista de DSC

Use a [estrutura do projeto](../ESTRUTURA_DO_PROJETO.md) para navegar no repositório. Os caminhos Java da tabela são relativos a [src/main/java/br/edu/ifrn/chamados](../src/main/java/br/edu/ifrn/chamados).

## Perguntas sobre o código

| Conceito | Onde mostrar | Pergunta e resposta curta |
| --- | --- | --- |
| IoC | `SistemaChamadosIfrnApplication.java`, `main` | **Quem controla a criação dos objetos?** O contêiner do Spring cria e conecta os beans necessários, seguindo a configuração e as classes descobertas na inicialização. |
| Injeção de dependência | `service/ChamadoService.java`, construtor | **Por que declarar as dependências no construtor?** Os colaboradores necessários ficam explícitos, podem ser finais e podem ser substituídos em testes unitários. |
| Ciclo de vida de um bean | `config/SecurityConfig.java`, `securityFilterChain` · `config/AdministradorInicial.java`, `run` | **Quando o filtro e o seed são preparados?** Os beans são criados quando o contexto é inicializado. O `CommandLineRunner` executa depois da configuração do contexto e da inicialização da persistência. |
| Camadas | `controller/ChamadoController.java` e `service/ChamadoService.java`, `abrir` | **Onde fica a regra de prioridade inicial?** No service. O controller valida a entrada e encaminha o pedido. O repository lida com o banco. |
| JPA | `model/Chamado.java`, campos `categoria`, `solicitante` e `tecnico` | **Qual lado define as chaves estrangeiras?** `Chamado` define suas chaves com `@ManyToOne` e `@JoinColumn`. `Interacao` guarda a referência ao chamado e ao autor. |
| LAZY e EAGER | `model/Chamado.java`, vínculos · `repository/ChamadoRepository.java`, `findAll` | **Quando uma relação LAZY é carregada?** Quando o código precisa da relação, salvo se a consulta já a carregar. Relações EAGER precisam estar disponíveis logo após a busca da entidade. |
| N+1 | `repository/ChamadoRepository.java`, `findAll` · `InteracaoRepository.java`, `findByChamadoIdOrderByDataHoraAscIdAsc` | **Como o projeto reduz consultas repetidas?** Usa `@EntityGraph` para carregar as relações to-one que os DTOs precisam nas listagens e o autor de cada interação no detalhe. |
| Transação | `service/ChamadoService.java`, `assumir` | **Por que usar `@Transactional`?** O bloqueio da linha, a leitura do status e sua atualização pertencem à mesma transação. |
| Concorrência | `repository/ChamadoRepository.java`, `buscarParaAtualizar` | **Dois técnicos podem assumir ao mesmo tempo?** A leitura com bloqueio de escrita serializa as ações. A segunda transação observa o novo status e recebe conflito. |
| DTO | `dto/ChamadoRequest.java` e `controller/ChamadoController.java`, `abrir` | **Por que receber um DTO?** O DTO delimita os dados aceitos pela API. A identidade, o status e a data inicial são definidos internamente. |
| MapStruct | `mapper/ChamadoMapper.java`, `toEntity` e `toResponse` | **Quem escreve a classe que faz a conversão?** O processador MapStruct gera uma implementação Java durante a compilação e o Spring injeta o bean no service. |
| `@Mapping` | `mapper/ChamadoMapper.java`, `RelacionamentosAchatados` e `toEntity` | **Onde a categoria entra no JSON do chamado?** O mapper lê `chamado.categoria.nome` para preencher `categoriaNome`. Na conversão de entrada, ignora o vínculo para o service validá-lo. |
| Conversão de listas | `mapper/InteracaoMapper.java`, `toResponseList` · `service/ChamadoService.java`, `detalhar` | **Como cada interação vira DTO?** O MapStruct gera a iteração e usa o mapeamento de um item para preencher a lista. |
| `@MappingTarget` | `mapper/UsuarioMapper.java`, `update` · `service/UsuarioService.java`, `atualizar` | **Por que a edição preserva campos omitidos?** O mapper recebe a entidade existente como alvo e ignora valores nulos na atualização parcial. Campos protegidos ficam fora do mapeamento. |
| Autenticação e autorização | `service/AuthService.java`, `login` · `service/ChamadoService.java`, `verificarVisibilidade` | **Qual a diferença?** Autenticação confirma a identidade. Autorização verifica se essa identidade pode realizar a ação sobre o recurso. |
| Spring Security | `config/SecurityConfig.java`, `authenticationManager` e `securityFilterChain` | **Como o login verifica as credenciais?** O gerenciador usa um provedor que carrega o usuário por e-mail e compara a senha com BCrypt. |
| `SecurityFilterChain` | `config/SecurityConfig.java`, `securityFilterChain` | **Quais rotas são públicas?** Registro e login por POST. As demais exigem autenticação, com regras adicionais por método e perfil. A sessão é stateless. |
| `SecurityContext` | `security/JwtAuthenticationFilter.java`, `autenticar` | **De onde o controller recebe o usuário?** O filtro registra a autenticação dessa requisição no contexto. `@AuthenticationPrincipal` injeta o principal no controller. |
| `UserDetails` | `model/Usuario.java`, `getUsername`, `getAuthorities` e `isEnabled` | **Como o Spring reconhece o perfil e estado?** A entidade fornece o e-mail como identidade, a authority derivada do tipo e o estado ativo. |
| `UserDetailsService` | `security/CustomUserDetailsService.java`, `loadUserByUsername` | **Por que carregar o usuário a cada token?** O estado e o perfil podem mudar depois que o token foi emitido. A consulta verifica o cadastro atual. |
| BCrypt | `security/Senhas.java`, `codificar` | **O que fica no PostgreSQL?** O hash BCrypt da senha. O login compara a senha apresentada com o hash usando o componente de segurança. |
| JWT | `security/JwtService.java`, `emitir` e `validar` | **O que vai no token?** E-mail no subject, perfil, ID, emissão e expiração. A API valida a assinatura e o limite de validade. |
| Filtro JWT | `security/JwtAuthenticationFilter.java`, `doFilterInternal` | **O que acontece com um token de técnico desativado?** O filtro recarrega o usuário, detecta que está desativado e retorna 401. |
| `@PreAuthorize` | `service/UsuarioService.java`, `desativar` · `service/ChamadoService.java`, `assumir` | **Para que serve a anotação?** Restringe a execução do método a perfis autorizados. O service ainda verifica o dono, o setor ou o vínculo quando a ação exige. |
| HTTP 401 e 403 | `security/RestSecurityHandler.java`, `commence` e `handle` | **Qual código um solicitante recebe ao ver chamado alheio?** 403 se a identidade foi validada e falta autorização. 401 indica autenticação ausente ou inválida. |
| Paginação com autorização | `service/ChamadoService.java`, `listar` e `consultar` · `specification/ChamadoSpecifications.java`, `visivelPara` | **Um filtro pode ampliar a visibilidade?** A consulta combina o filtro com o escopo obrigatório usando AND. Os totais são calculados sobre o conjunto permitido. |
| Flyway | `src/main/resources/db/migration/V3__adicionar_credenciais_e_perfil_admin.sql` e `application.properties` | **Quem atualiza o esquema?** O Flyway aplica migrations e registra checksums. O Hibernate valida a compatibilidade. |
| Dockerfile, imagem e contêiner | `Dockerfile`, estágios Maven e JRE | **Qual a diferença entre imagem e contêiner?** A imagem embala a aplicação e o runtime. O contêiner é uma instância em execução daquela imagem. |
| Volume | `docker-compose.yml`, `postgres_data` | **Por que o chamado permanece após reiniciar?** Os dados do PostgreSQL estão em um volume persistente que permanece ligado ao serviço. |
| Docker Compose | `docker-compose.yml`, `healthcheck` e `depends_on` | **Como a API espera o banco?** O Compose inicia o PostgreSQL, verifica o healthcheck e só então inicia a API. |

Os cinco arquivos gerados ficam em `target/generated-sources/annotations/br/edu/ifrn/chamados/mapper/` depois de `mvn compile`. Abra `ChamadoMapperImpl.java` para mostrar o achatamento e `UsuarioMapperImpl.java` para mostrar os testes de campos nulos da atualização parcial. As interfaces em `src/main/java` são os arquivos que você edita.

## Demonstração em cinco minutos

1. Rode `docker compose up` e aponte nos logs as migrations e a inicialização da API.
2. Importe a [coleção Insomnia](<../Sistema de Chamados IFRN.insomnia.yaml>), selecione o ambiente **Local** e execute as requisições da pasta **Demonstração da entrevista** em ordem. Mostre o login do ADMIN, o técnico cadastrado no setor e o registro do solicitante.
3. Mostre o solicitante autenticado abrindo o chamado, o técnico assumindo, a interação, a resolução e o detalhe final. Aponte os IDs e tokens capturados pelas requisições.
4. Mostre o retorno 401 sem credencial e o 403 quando um solicitante tenta executar uma ação de técnico.
5. Abra o método `ChamadoService.assumir`, a consulta com bloqueio e um mapper gerado. Explique uma decisão em cada arquivo.

## Relação com o seu Projeto Integrador

Prepare exemplos do seu PI real. Qual parte você implementou e onde ela pode ser localizada no código? Como as camadas, a persistência ou a autenticação estão organizadas? Qual decisão técnica você tomou, qual alternativa considerou e como verificou se a decisão funcionou?

Referências para revisar os mecanismos de [autenticação do Spring Security](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/dao-authentication-provider.html) e [geração de mappers](https://mapstruct.org/documentation/stable/reference/html/).
