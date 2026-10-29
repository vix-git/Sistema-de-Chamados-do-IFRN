package br.edu.ifrn.chamados.exception;

import java.time.LocalDateTime;

public record ErroRespostaDTO(
        LocalDateTime timestamp,
        int status,
        String mensagem,
        String caminho
) {
}
