package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.model.Usuario;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService usuarios;
    private final RestSecurityHandler erros;

    public JwtAuthenticationFilter(JwtService jwtService, CustomUserDetailsService usuarios,
                                   RestSecurityHandler erros) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
        this.erros = erros;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String caminho = request.getServletPath();
        return "POST".equals(request.getMethod())
                && ("/auth/login".equals(caminho) || "/auth/registrar".equals(caminho));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null) {
            try {
                autenticar(authorization);
            } catch (JwtException | AuthenticationException exception) {
                SecurityContextHolder.clearContext();
                erros.commence(request, response, new BadCredentialsException("Credencial inválida."));
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private void autenticar(String authorization) {
        if (!authorization.regionMatches(true, 0, "Bearer ", 0, 7) || authorization.length() <= 7) {
            throw new BadCredentialsException("Credencial inválida.");
        }
        Jwt jwt = jwtService.validar(authorization.substring(7));
        Usuario usuario = usuarios.loadUserByUsername(jwt.getSubject());
        if (!usuario.isEnabled()
                || !usuario.getId().toString().equals(jwt.getClaimAsString("usuarioId"))
                || !usuario.getTipo().name().equals(jwt.getClaimAsString("perfil"))) {
            throw new BadCredentialsException("Credencial inválida.");
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                usuario, null, usuario.getAuthorities()));
        SecurityContextHolder.setContext(context);
    }
}
