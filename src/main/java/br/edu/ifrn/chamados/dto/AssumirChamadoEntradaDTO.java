package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotNull;

public record AssumirChamadoEntradaDTO(
        @NotNull(message = "O tecnicoId é obrigatório.") Long tecnicoId
) {
}
