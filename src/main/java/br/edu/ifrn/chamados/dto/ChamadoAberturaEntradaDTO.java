package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.PrioridadeChamado;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChamadoAberturaEntradaDTO(
        @NotBlank(message = "O título é obrigatório.")
        @Size(max = 160, message = "O título deve ter no máximo 160 caracteres.")
        String titulo,
        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 4000, message = "A descrição deve ter no máximo 4000 caracteres.")
        String descricao,
        @NotBlank(message = "O local é obrigatório.")
        @Size(max = 180, message = "O local deve ter no máximo 180 caracteres.")
        String local,
        @NotNull(message = "A categoriaId é obrigatória.")
        Long categoriaId,
        @NotNull(message = "O solicitanteId é obrigatório.")
        Long solicitanteId,
        PrioridadeChamado prioridade
) {
}
