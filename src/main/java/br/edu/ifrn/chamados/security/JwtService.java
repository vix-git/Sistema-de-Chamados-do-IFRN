package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.model.Usuario;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Service
public class JwtService {

    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final long expiracaoEmSegundos;

    public JwtService(@Value("${app.jwt.secret}") String segredo,
                      @Value("${app.jwt.expiration}") long expiracaoEmSegundos) {
        if (expiracaoEmSegundos <= 0) {
            throw new IllegalArgumentException("JWT_EXPIRATION deve ser positivo.");
        }
        byte[] bytes = chave(segredo);
        var chave = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(chave));
        this.decoder = NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
        this.expiracaoEmSegundos = expiracaoEmSegundos;
    }

    public String emitir(Usuario usuario) {
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getEmail())
                .issuedAt(agora)
                .expiresAt(agora.plusSeconds(expiracaoEmSegundos))
                .claim("perfil", usuario.getTipo().name())
                .claim("usuarioId", usuario.getId().toString())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public Jwt validar(String token) {
        Jwt jwt = decoder.decode(token);
        if (jwt.getSubject() == null || jwt.getSubject().isBlank()
                || jwt.getExpiresAt() == null || !Instant.now().isBefore(jwt.getExpiresAt())) {
            throw new JwtException("Token inválido ou expirado.");
        }
        return jwt;
    }

    private static byte[] chave(String segredo) {
        if (segredo.isBlank()) {
            byte[] chave = new byte[32];
            new SecureRandom().nextBytes(chave);
            return chave;
        }
        byte[] chave;
        try {
            chave = Base64.getDecoder().decode(segredo.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("JWT_SECRET deve estar em Base64.");
        }
        if (chave.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET precisa conter ao menos 32 bytes.");
        }
        return chave;
    }
}
