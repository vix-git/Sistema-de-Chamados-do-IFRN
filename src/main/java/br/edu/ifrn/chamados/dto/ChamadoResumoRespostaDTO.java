package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.PrioridadeChamado;
import br.edu.ifrn.chamados.model.StatusChamado;

import java.time.LocalDateTime;

public record ChamadoResumoRespostaDTO(
        Long id,
        String titulo,
        String local,
        PrioridadeChamado prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        Long categoriaId,
        String categoriaNome,
        Long setorId,
        Long solicitanteId,
        String solicitanteNome,
        Long tecnicoId,
        String tecnicoNome
) {
}
