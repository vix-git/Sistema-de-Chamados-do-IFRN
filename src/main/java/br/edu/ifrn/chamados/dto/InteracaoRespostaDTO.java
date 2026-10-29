package br.edu.ifrn.chamados.dto;

import java.time.LocalDateTime;

public record InteracaoRespostaDTO(
        Long id,
        String texto,
        LocalDateTime dataHora,
        Long autorId,
        String autorNome
) {
}
