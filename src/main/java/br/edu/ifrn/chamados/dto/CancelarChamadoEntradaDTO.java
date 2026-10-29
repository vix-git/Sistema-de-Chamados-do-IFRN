package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotNull;

public record CancelarChamadoEntradaDTO(
        @NotNull(message = "O solicitanteId é obrigatório.") Long solicitanteId
) {
}
