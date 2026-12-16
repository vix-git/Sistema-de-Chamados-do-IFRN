package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.exception.ErroRespostaDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class RestSecurityHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    public static final String NAO_AUTENTICADO = "Autenticação inválida ou ausente.";
    public static final String ACESSO_NEGADO = "Você não possui permissão para acessar este recurso.";

    private final ObjectMapper json;

    public RestSecurityHandler(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        responder(request, response, HttpStatus.UNAUTHORIZED, NAO_AUTENTICADO);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException {
        responder(request, response, HttpStatus.FORBIDDEN, ACESSO_NEGADO);
    }

    private void responder(HttpServletRequest request, HttpServletResponse response,
                           HttpStatus status, String mensagem) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(),
                new ErroRespostaDTO(LocalDateTime.now(), status.value(), mensagem, request.getRequestURI()));
    }
}
