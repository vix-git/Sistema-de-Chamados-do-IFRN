# Sistema de Chamados do IFRN

API REST para centralizar chamados de suporte do IFRN, como problemas em computadores, rede, projetores e infraestrutura. Um solicitante abre a demanda, o técnico do setor responsável a assume, registra o atendimento e a resolve. Não há frontend nem autenticação: o usuário responsável é informado pelo ID no corpo da requisição.

Projeto acadêmico individual da disciplina Desenvolvimento de Sistemas Corporativos, do curso de Análise e Desenvolvimento de Sistemas (IFRN).

## Tecnologias

- Java 21 e Spring Boot 4.1.2
- Maven, Spring Web MVC, Spring Data JPA e Bean Validation
- PostgreSQL e Flyway
- Docker e Docker Compose

## Arquitetura

O código usa arquitetura em camadas sob `br.edu.ifrn.chamados`:

- `controller`: entrada HTTP, validação estrutural e respostas;
- `service`: regras de negócio e transações;
- `repository`: acesso a dados com `JpaRepository` e Specifications;
- `model`: entidades JPA e enums;
- `dto`: contratos de entrada e saída, incluindo paginação;
- `specification`: filtros combináveis;
- `exception`: exceções de domínio e tratamento global;
- `config`: configuração de paginação.

Entidades JPA nunca são devolvidas diretamente pela API. A injeção de dependências é por construtor e os controllers não contêm regras de negócio.

## Domínio e relacionamentos

| Entidade | Descrição e relacionamentos |
|---|---|
| `Setor` | Nome e sigla única. Possui categorias e técnicos. |
| `Categoria` | Nome e descrição; pertence a um setor e classifica chamados. |
| `Usuario` | Nome, email único, matrícula e tipo (`SOLICITANTE` ou `TECNICO`). Técnico obrigatoriamente pertence a um setor. |
| `Chamado` | Tem solicitante, categoria e opcionalmente técnico responsável; contém prioridade, status, datas, solução e interações. |
| `Interacao` | Texto e data/hora; pertence a um chamado e possui um autor. |

Os enums são persistidos como texto (`EnumType.STRING`). As chaves estrangeiras são restritivas para evitar exclusões em cascata de históricos.

## Regras de negócio e ciclo de vida

Todo chamado nasce com `ABERTO`, data de abertura gerada pelo sistema e prioridade `MEDIA` quando não informada. Somente `SOLICITANTE` abre chamados.

O técnico só assume chamado `ABERTO` cuja categoria seja do seu setor; então passa a ser o responsável e o status se torna `EM_ATENDIMENTO`. Apenas esse técnico pode resolver, e a solução é obrigatória. Apenas o solicitante original pode cancelar enquanto o chamado estiver `ABERTO`.

```text
ABERTO ──> EM_ATENDIMENTO ──> RESOLVIDO
   └────────────────────────> CANCELADO
```

Não há outras transições. Chamados `RESOLVIDO` e `CANCELADO` não aceitam alterações ou novas interações. Interações só podem ser registradas pelo solicitante original ou pelo técnico atribuído. Categorias com chamados e setores com chamados nas categorias não podem ser excluídos; vínculos de categorias e técnicos também bloqueiam a remoção do setor.

## Endpoints

| Recurso | Operações |
|---|---|
| Setores | `POST /setores`, `GET /setores`, `GET /setores/{id}`, `PUT /setores/{id}`, `DELETE /setores/{id}` |
| Categorias | `POST /categorias`, `GET /categorias`, `GET /categorias/{id}`, `PUT /categorias/{id}`, `DELETE /categorias/{id}`, `GET /setores/{id}/categorias` |
| Usuários | `POST /usuarios`, `GET /usuarios`, `GET /usuarios/{id}`, `PUT /usuarios/{id}` |
| Chamados | `POST /chamados`, `GET /chamados`, `GET /chamados/{id}`, `GET /usuarios/{id}/chamados`, `PATCH /chamados/{id}/assumir`, `PATCH /chamados/{id}/resolver`, `PATCH /chamados/{id}/cancelar`, `POST /chamados/{id}/interacoes` |

`POST /chamados` e `POST /chamados/{id}/interacoes` retornam `201`; consultas e `PATCH` retornam `200`; exclusões bem-sucedidas retornam `204`.

## Exemplos de uso

Abrir chamado:

```http
POST /chamados
Content-Type: application/json

{
  "titulo": "Computador não liga",
  "descricao": "O computador 12 não inicia.",
  "local": "Laboratório 02",
  "categoriaId": 1,
  "solicitanteId": 1,
  "prioridade": "ALTA"
}
```

Assumir:

```http
PATCH /chamados/1/assumir
Content-Type: application/json

{ "tecnicoId": 3 }
```

Resolver:

```http
PATCH /chamados/1/resolver
Content-Type: application/json

{
  "tecnicoId": 3,
  "solucao": "Fonte substituída e equipamento testado."
}
```

Uma resposta de listagem segue este formato:

```json
{
  "conteudo": [{ "id": 1, "titulo": "Computador não liga", "status": "ABERTO" }],
  "pagina": 0,
  "tamanho": 10,
  "totalElementos": 1,
  "totalPaginas": 1
}
```

O arquivo [api-requests.http](api-requests.http) contém requisições executáveis no IntelliJ para todos os endpoints, fluxos válidos e erros 400, 404 e 409. Ele documenta a ordem quando uma requisição depende de outra.

## Paginação e filtros

Toda rota `GET` que retorna coleção usa `page`, `size` e `sort`. O tamanho padrão é 10 e o máximo é 50 (valores maiores são limitados automaticamente). Exemplo:

```text
GET /chamados?page=0&size=10&sort=dataAbertura,desc
```

Os filtros podem ser combinados e filtros ausentes são ignorados:

| Rota | Filtros |
|---|---|
| `GET /setores` | `nome` (trecho, sem distinguir maiúsculas/minúsculas) |
| `GET /categorias` | `nome`, `setorId` |
| `GET /usuarios` | `nome`, `tipo`, `setorId` |
| `GET /chamados` | `status`, `prioridade`, `setorId`, `categoriaId`, `solicitanteId`, `tecnicoId`, `dataInicio`, `dataFim` |
| `GET /usuarios/{id}/chamados` | `status` |

`dataInicio` e `dataFim` usam ISO-8601 com data e hora, por exemplo `2026-01-01T00:00:00`, e filtram a data de abertura. Na listagem por usuário, solicitantes veem chamados que abriram e técnicos veem aqueles a eles atribuídos.

## Erros

| Código | Uso |
|---|---|
| 400 | Corpo inválido, campo obrigatório ausente, e-mail inválido ou parâmetro inválido. |
| 404 | Recurso não encontrado. |
| 409 | Regra de negócio, email/sigla duplicados ou violação de integridade. |

Todas as falhas possuem o mesmo formato, sem stack trace:

```json
{
  "timestamp": "2026-11-13T12:00:00",
  "status": 409,
  "mensagem": "O técnico não pertence ao setor responsável por esta categoria.",
  "caminho": "/chamados/1/assumir"
}
```

## Executar com Docker

O modo recomendado é:

```bash
docker compose up --build
```

A API ficará em `http://localhost:8080`; o PostgreSQL usa volume persistente, healthcheck e rede própria. A API só inicia após o banco estar saudável. Os valores padrão já permitem a primeira execução sem criar `.env`.

Para personalizar portas ou credenciais, copie o arquivo de exemplo e ajuste as variáveis:

```bash
cp .env.example .env
docker compose up --build
```

Variáveis: `API_PORT`, `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PASSWORD`.

## Executar localmente com Maven

É necessário PostgreSQL acessível. Configure as variáveis sem registrar senhas no repositório:

```bash
export DB_URL='jdbc:postgresql://localhost:5432/chamados_ifrn'
export DB_USERNAME='postgres'
export DB_PASSWORD='sua_senha'
mvn spring-boot:run
```

Para compilar e empacotar:

```bash
mvn clean package
```

## Migrations do Flyway

As migrations estão em `src/main/resources/db/migration`:

- `V1__criar_tabelas.sql`: tabelas, restrições, chaves e índices;
- `V2__inserir_dados_iniciais.sql`: 2 setores, 4 categorias e 4 usuários (dois solicitantes e dois técnicos).

Ao iniciar, o Flyway registra cada migration aplicada na tabela `flyway_schema_history`. Para cada arquivo, ele grava um **checksum**, uma assinatura calculada do conteúdo. Se uma migration já aplicada for modificada, o checksum deixa de coincidir e o Flyway interrompe a inicialização para proteger o histórico do banco.

Por isso migrations executadas não devem ser alteradas: mudanças posteriores devem usar um novo arquivo com versão sequencial. O projeto usa `spring.jpa.hibernate.ddl-auto=validate`, que apenas confere se o modelo e o esquema são compatíveis. `ddl-auto=update` não é adequado para produção porque altera o banco sem um histórico revisável, previsível ou versionado. Migrations versionadas permitem auditoria, repetibilidade e evolução segura do esquema entre ambientes.
