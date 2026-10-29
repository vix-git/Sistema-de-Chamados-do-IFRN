package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolverChamadoEntradaDTO(
        @NotNull(message = "O tecnicoId é obrigatório.") Long tecnicoId,
        @NotBlank(message = "A solução é obrigatória.")
        @Size(max = 4000, message = "A solução deve ter no máximo 4000 caracteres.")
        String solucao
) {
}
