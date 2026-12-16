package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InteracaoRequest(
        @NotBlank(message = "O texto da interação é obrigatório.")
        @Size(max = 4000, message = "O texto deve ter no máximo 4000 caracteres.")
        String texto
) {
}
