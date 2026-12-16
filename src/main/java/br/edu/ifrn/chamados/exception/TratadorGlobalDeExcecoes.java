package br.edu.ifrn.chamados.exception;

import br.edu.ifrn.chamados.security.RestSecurityHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class TratadorGlobalDeExcecoes {

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErroRespostaDTO> tratarAutenticacao(AuthenticationException exception,
                                                              HttpServletRequest requisicao) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(corpo(HttpStatus.UNAUTHORIZED, RestSecurityHandler.NAO_AUTENTICADO, requisicao));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroRespostaDTO> tratarAcessoNegado(AccessDeniedException exception,
                                                              HttpServletRequest requisicao) {
        return resposta(HttpStatus.FORBIDDEN, RestSecurityHandler.ACESSO_NEGADO, requisicao);
    }

    @ExceptionHandler(ParametroInvalidoException.class)
    public ResponseEntity<ErroRespostaDTO> tratarParametroInvalido(ParametroInvalidoException exception,
                                                                    HttpServletRequest requisicao) {
        return resposta(HttpStatus.BAD_REQUEST, exception.getMessage(), requisicao);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroRespostaDTO> tratarRotaInexistente(NoResourceFoundException exception,
                                                                 HttpServletRequest requisicao) {
        return resposta(HttpStatus.NOT_FOUND, "Rota não encontrada.", requisicao);
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroRespostaDTO> tratarNaoEncontrado(
            RecursoNaoEncontradoException excecao, HttpServletRequest requisicao) {
        return resposta(HttpStatus.NOT_FOUND, excecao.getMessage(), requisicao);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroRespostaDTO> tratarRegraNegocio(
            RegraNegocioException excecao, HttpServletRequest requisicao) {
        return resposta(HttpStatus.CONFLICT, excecao.getMessage(), requisicao);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroRespostaDTO> tratarIntegridade(
            DataIntegrityViolationException excecao, HttpServletRequest requisicao) {
        return resposta(HttpStatus.CONFLICT,
                "A operação viola a integridade dos dados relacionados.", requisicao);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroRespostaDTO> tratarValidacao(
            MethodArgumentNotValidException excecao, HttpServletRequest requisicao) {
        String mensagem = excecao.getBindingResult().getFieldErrors().stream()
                .map(this::mensagemCampo)
                .collect(Collectors.joining("; "));
        return resposta(HttpStatus.BAD_REQUEST, mensagem, requisicao);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            ConstraintViolationException.class})
    public ResponseEntity<ErroRespostaDTO> tratarRequisicaoInvalida(
            Exception excecao, HttpServletRequest requisicao) {
        return resposta(HttpStatus.BAD_REQUEST, "Dados da requisição são inválidos.", requisicao);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroRespostaDTO> tratarErroInesperado(Exception excecao, HttpServletRequest requisicao) {
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocorreu um erro interno ao processar a requisição.", requisicao);
    }

    private String mensagemCampo(FieldError erro) {
        return erro.getField() + ": " + erro.getDefaultMessage();
    }

    private ResponseEntity<ErroRespostaDTO> resposta(
            HttpStatus status, String mensagem, HttpServletRequest requisicao) {
        return ResponseEntity.status(status).body(corpo(status, mensagem, requisicao));
    }

    private ErroRespostaDTO corpo(HttpStatus status, String mensagem, HttpServletRequest requisicao) {
        return new ErroRespostaDTO(LocalDateTime.now(), status.value(), mensagem, requisicao.getRequestURI());
    }
}
