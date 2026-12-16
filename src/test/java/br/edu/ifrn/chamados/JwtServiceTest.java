package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.security.JwtService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    @Test
    void emiteAsClaimsDoUsuarioSemCredenciais() {
        var service = new JwtService("", 60);
        var usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 123L);
        usuario.setEmail("usuario@example.test");
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        usuario.setSenha("valor interno ao usuário");

        var jwt = service.validar(service.emitir(usuario));

        assertThat(jwt.getSubject()).isEqualTo(usuario.getEmail());
        assertThat(jwt.getClaimAsString("perfil")).isEqualTo("SOLICITANTE");
        assertThat(jwt.getClaimAsString("usuarioId")).isEqualTo("123");
        assertThat(jwt.getExpiresAt()).isAfter(jwt.getIssuedAt());
        assertThat(jwt.getClaims()).doesNotContainKeys("senha", "password", "hash");
    }

    @Test
    void rejeitaTokenDeOutraChaveETokenExpirado() {
        byte[] chave = new byte[32];
        new SecureRandom().nextBytes(chave);
        var service = new JwtService(Base64.getEncoder().encodeToString(chave), 60);
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(chave));
        Instant instante = Instant.now();
        var claims = JwtClaimsSet.builder().subject("usuario@example.test").issuedAt(instante.minusSeconds(10))
                .expiresAt(instante.minusSeconds(1)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String expirado = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        assertThatThrownBy(() -> service.validar(expirado)).isInstanceOf(JwtException.class);

        var usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 1L);
        usuario.setEmail("usuario@example.test");
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        String tokenDeOutraChave = new JwtService("", 60).emitir(usuario);
        assertThatThrownBy(() -> service.validar(tokenDeOutraChave)).isInstanceOf(JwtException.class);
    }
}
