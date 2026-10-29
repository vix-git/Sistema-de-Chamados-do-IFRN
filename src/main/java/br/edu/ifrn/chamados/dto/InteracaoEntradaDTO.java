package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InteracaoEntradaDTO(
        @NotNull(message = "O autorId é obrigatório.") Long autorId,
        @NotBlank(message = "O texto da interação é obrigatório.")
        @Size(max = 4000, message = "O texto deve ter no máximo 4000 caracteres.")
        String texto
) {
}
