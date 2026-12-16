package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.repository.UsuarioRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class ApiPostgresTest {

    private static final String SENHA = "ExemploLocal-123!";

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    private static ServletWebServerApplicationContext aplicacao;
    private static int porta;
    private static ObjectMapper json;
    private static UsuarioRepository usuarios;
    private static BCryptPasswordEncoder encoder;

    @BeforeAll
    static void iniciarApi() {
        aplicacao = (ServletWebServerApplicationContext) new SpringApplicationBuilder(SistemaChamadosIfrnApplication.class)
                .run("--server.port=0",
                        "--spring.datasource.url=" + postgres.getJdbcUrl(),
                        "--spring.datasource.username=" + postgres.getUsername(),
                        "--spring.datasource.password=" + postgres.getPassword(),
                        "--app.admin.email=admin@ifrn.edu.br", "--app.admin.senha=Admin123!");
        porta = aplicacao.getWebServer().getPort();
        json = aplicacao.getBean(ObjectMapper.class);
        usuarios = aplicacao.getBean(UsuarioRepository.class);
        encoder = aplicacao.getBean(BCryptPasswordEncoder.class);
    }

    @AfterAll
    static void encerrarApi() {
        if (aplicacao != null) {
            aplicacao.close();
        }
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Test
    void registroLoginEProtecaoDaApi() throws Exception {
        var conta = registro("auth");
        long id = conta.resposta().path("id").asLong();
        assertThat(conta.resposta().path("tipo").asString()).isEqualTo("SOLICITANTE");
        assertThat(conta.resposta().has("senha")).isFalse();
        assertThat(conta.resposta().has("password")).isFalse();
        var usuario = usuarios.findById(id).orElseThrow();
        assertThat(encoder.matches(SENHA, usuario.getSenha())).isTrue();

        chamar("POST", "/auth/registrar", null, cadastro(conta.email()), 409);
        for (String perfil : List.of("ADMIN", "TECNICO")) {
            chamar("POST", "/auth/registrar", null,
                    Map.of("nome", "Registro", "email", email("perfil"), "senha", SENHA, "matricula", "11",
                            "tipo", perfil), 400);
        }
        chamar("GET", "/chamados", null, null, 401);
        chamar("GET", "/chamados", "invalido", null, 401);
        chamar("POST", "/auth/login", null, Map.of("email", conta.email(), "senha", "Senha diferente"), 401);
        chamar("GET", "/usuarios/" + id, conta.token(), null, 200);
        chamar("GET", "/usuarios", conta.token(), null, 403);
        chamar("POST", "/setores", conta.token(), Map.of("nome", "Teste", "sigla", "NEG"), 403);
    }

    @Test
    void atendimentoAplicaDonoSetorPerfisECancelamento() throws Exception {
        String admin = login("admin@ifrn.edu.br");
        var titular = registro("titular");
        var outraPessoa = registro("outro");
        var tecnico = tecnico(admin, 1);
        var outroTecnico = tecnico(admin, 1);
        var outroSetor = tecnico(admin, 2);

        long chamado = abrir(titular, 1);
        long chamadoDeOutro = abrir(outraPessoa, 4);
        String rota = "/chamados/" + chamado;
        chamar("GET", rota, outraPessoa.token(), null, 403);
        chamar("GET", rota, outroSetor.token(), null, 403);
        chamar("GET", "/usuarios/" + titular.resposta().path("id").asLong() + "/chamados",
                outraPessoa.token(), null, 403);
        var soProprios = chamar("GET", "/chamados?solicitanteId=" + titular.resposta().path("id").asLong(),
                outraPessoa.token(), null, 200);
        assertThat(soProprios.path("totalElements").asInt()).isZero();
        var soSetor = chamar("GET", "/chamados?setorId=1", outroSetor.token(), null, 200);
        assertThat(soSetor.path("totalElements").asInt()).isZero();
        var administrador = chamar("GET", "/chamados?sort=id,desc", admin, null, 200);
        assertThat(administrador.path("totalElements").asInt()).isGreaterThanOrEqualTo(2);
        var doSetor = chamar("GET", "/chamados?setorId=1&status=ABERTO&prioridade=MEDIA&size=80",
                tecnico.token(), null, 200);
        assertThat(doSetor.path("size").asInt()).isEqualTo(50);

        chamar("PATCH", rota + "/assumir", titular.token(), null, 403);
        chamar("PATCH", rota + "/assumir", outroSetor.token(), null, 403);
        chamar("PATCH", rota + "/resolver", tecnico.token(), Map.of("solucao", "Antes de assumir"), 409);
        assertThat(chamar("PATCH", rota + "/assumir", tecnico.token(), null, 200).path("status").asString())
                .isEqualTo("EM_ATENDIMENTO");
        chamar("PATCH", rota + "/assumir", tecnico.token(), null, 409);
        chamar("PATCH", rota + "/cancelar", titular.token(), null, 409);
        chamar("PATCH", rota + "/resolver", outroTecnico.token(), Map.of("solucao", "Outra pessoa"), 403);
        chamar("PATCH", rota + "/resolver", tecnico.token(), Map.of("solucao", " "), 400);
        chamar("POST", rota + "/interacoes", titular.token(), Map.of("texto", "Solicitante"), 201);
        chamar("POST", rota + "/interacoes", tecnico.token(), Map.of("texto", "Técnico"), 201);
        var resolvido = chamar("PATCH", rota + "/resolver", tecnico.token(), Map.of("solucao", "Resolvido"), 200);
        assertThat(resolvido.path("dataFechamento").isTextual()).isTrue();
        assertThat(chamar("GET", rota, titular.token(), null, 200).path("interacoes").size()).isEqualTo(2);
        chamar("POST", rota + "/interacoes", titular.token(), Map.of("texto", "Após resolução"), 409);
        chamar("PATCH", rota + "/resolver", tecnico.token(), Map.of("solucao", "Já resolvido"), 409);
        chamar("PATCH", rota + "/cancelar", titular.token(), null, 409);
        chamar("PATCH", rota + "/assumir", tecnico.token(), null, 409);
        String cancelamento = "/chamados/" + chamadoDeOutro;
        chamar("PATCH", cancelamento + "/cancelar", titular.token(), null, 403);
        chamar("PATCH", cancelamento + "/cancelar", outraPessoa.token(), null, 200);
        chamar("PATCH", cancelamento + "/assumir", outroSetor.token(), null, 409);
        chamar("PATCH", cancelamento + "/resolver", outroSetor.token(), Map.of("solucao", "Encerrado"), 409);
        chamar("PATCH", cancelamento + "/cancelar", outraPessoa.token(), null, 409);
        chamar("POST", cancelamento + "/interacoes", outraPessoa.token(), Map.of("texto", "Encerrado"), 409);
        chamar("DELETE", "/categorias/1", admin, null, 409);
        chamar("DELETE", "/setores/1", admin, null, 409);
    }

    @Test
    void desativacaoBloqueiaLoginETokenJaEmitido() throws Exception {
        String admin = login("admin@ifrn.edu.br");
        var tecnico = tecnico(admin, 1);
        String rota = "/usuarios/" + tecnico.resposta().path("id").asLong();
        var atualizado = chamar("PUT", rota, admin, Map.of("nome", "Novo nome"), 200);
        assertThat(atualizado.path("nome").asString()).isEqualTo("Novo nome");
        assertThat(atualizado.path("email").asString()).isEqualTo(tecnico.email());
        chamar("GET", "/chamados", tecnico.token(), null, 200);
        assertThat(chamar("PATCH", rota + "/desativar", admin, null, 200).path("ativo").asBoolean()).isFalse();
        chamar("GET", "/chamados", tecnico.token(), null, 401);
        chamar("POST", "/auth/login", null, Map.of("email", tecnico.email(), "senha", SENHA), 401);
    }

    @Test
    void filtrosEDadosDefinidosNoServidor() throws Exception {
        String admin = login("admin@ifrn.edu.br");
        var titular = registro("filtro");
        abrir(titular, 1);
        chamar("POST", "/chamados", titular.token(),
                Map.of("titulo", "Teste", "descricao", "Teste", "local", "Lab", "categoriaId", 1,
                        "solicitanteId", 123), 400);
        chamar("GET", "/chamados?size=abc", titular.token(), null, 400);
        chamar("GET", "/chamados?sort=campoInexistente", titular.token(), null, 400);
        chamar("GET", "/chamados?dataInicio=2026-12-02T10:00:00&dataFim=2026-12-01T10:00:00",
                titular.token(), null, 400);
        var periodo = chamar("GET", "/chamados?dataInicio=2000-01-01T00:00:00&dataFim=2090-01-01T00:00:00",
                titular.token(), null, 200);
        assertThat(periodo.path("totalElements").asInt()).isEqualTo(1);
        assertThat(periodo.path("totalPages").asInt()).isEqualTo(1);
        assertThat(periodo.path("number").asInt()).isZero();
        assertThat(periodo.path("size").asInt()).isEqualTo(10);
        assertThat(chamar("GET", "/setores/1/categorias?nome=sem-correspondencia",
                titular.token(), null, 200).path("totalElements").asInt()).isZero();

        var setor = chamar("POST", "/setores", admin, Map.of("nome", "Setor novo", "sigla", "TESTE"), 201);
        long setorId = setor.path("id").asLong();
        var categoria = chamar("POST", "/categorias", admin,
                Map.of("nome", "Rede", "descricao", "Suporte", "setorId", setorId), 201);
        assertThat(categoria.path("setorNome").asString()).isEqualTo("Setor novo");
        chamar("DELETE", "/categorias/" + categoria.path("id").asLong(), admin, null, 204);
        chamar("DELETE", "/setores/" + setorId, admin, null, 204);
        chamar("GET", "/chamados/999999", titular.token(), null, 404);
    }

    @Test
    void apenasUmTecnicoConsegueAssumirConcorrentemente() throws Exception {
        String admin = login("admin@ifrn.edu.br");
        long id = abrir(registro("concorrencia"), 1);
        var primeiro = tecnico(admin, 1);
        var segundo = tecnico(admin, 1);
        String rota = "/chamados/" + id + "/assumir";
        var a = http.sendAsync(requisicao("PATCH", rota, primeiro.token(), null), HttpResponse.BodyHandlers.ofString());
        var b = http.sendAsync(requisicao("PATCH", rota, segundo.token(), null), HttpResponse.BodyHandlers.ofString());
        CompletableFuture.allOf(a, b).get(15, java.util.concurrent.TimeUnit.SECONDS);
        assertThat(List.of(a.join().statusCode(), b.join().statusCode())).containsExactlyInAnyOrder(200, 409);
    }

    @Test
    void migraBancoDaVersaoUmPreservandoDados() throws Exception {
        String schema = "legado";
        var configuracao = Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .defaultSchema(schema).schemas(schema);
        configuracao.target("2").load().migrate();
        var novaVersao = configuracao.target("3").load().migrate();
        assertThat(novaVersao.migrationsExecuted).isEqualTo(1);
        try (var con = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var stmt = con.createStatement();
             var rs = stmt.executeQuery("select count(*), count(senha), count(*) filter (where ativo) from legado.usuarios")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getInt(1)).isEqualTo(4);
            assertThat(rs.getInt(2)).isZero();
            assertThat(rs.getInt(3)).isZero();
        }
    }

    private Conta registro(String prefixo) throws Exception {
        String email = email(prefixo);
        return new Conta(email, chamar("POST", "/auth/registrar", null, cadastro(email), 201), login(email));
    }

    private Conta tecnico(String admin, long setor) throws Exception {
        String email = email("tecnico");
        var resposta = chamar("POST", "/usuarios", admin,
                Map.of("nome", "Técnico", "email", email, "senha", SENHA, "matricula", "456", "setorId", setor), 201);
        return new Conta(email, resposta, login(email));
    }

    private String login(String email) throws Exception {
        return chamar("POST", "/auth/login", null, Map.of("email", email,
                "senha", email.equals("admin@ifrn.edu.br") ? "Admin123!" : SENHA), 200).path("token").asString();
    }

    private Map<String, String> cadastro(String email) {
        return Map.of("nome", "Solicitante", "email", email, "senha", SENHA, "matricula", "123");
    }

    private long abrir(Conta conta, long categoria) throws Exception {
        var resposta = chamar("POST", "/chamados", conta.token(),
                Map.of("titulo", "Chamado", "descricao", "Descrição", "local", "Local", "categoriaId", categoria), 201);
        assertThat(resposta.path("status").asString()).isEqualTo("ABERTO");
        assertThat(resposta.path("prioridade").asString()).isEqualTo("MEDIA");
        return resposta.path("id").asLong();
    }

    private JsonNode chamar(String metodo, String caminho, String token, Object body, int esperado) throws Exception {
        var resposta = http.send(requisicao(metodo, caminho, token, body), HttpResponse.BodyHandlers.ofString());
        assertThat(resposta.statusCode()).as("%s %s", metodo, caminho).isEqualTo(esperado);
        if (esperado == 204) {
            return null;
        }
        var node = json.readTree(resposta.body());
        if (esperado >= 400) {
            assertThat(node.path("status").asInt()).isEqualTo(esperado);
            assertThat(node.path("mensagem").asString()).isNotBlank();
            assertThat(node.path("timestamp").isTextual()).isTrue();
            assertThat(node.path("caminho").asString()).startsWith("/");
        }
        return node;
    }

    private HttpRequest requisicao(String metodo, String caminho, String token, Object body) {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .timeout(Duration.ofSeconds(10));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body == null) {
            return request.method(metodo, HttpRequest.BodyPublishers.noBody()).build();
        }
        return request.header("Content-Type", "application/json")
                .method(metodo, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
    }

    private String email(String prefixo) {
        return prefixo + UUID.randomUUID() + "@example.test";
    }

    private record Conta(String email, JsonNode resposta, String token) {}
}
