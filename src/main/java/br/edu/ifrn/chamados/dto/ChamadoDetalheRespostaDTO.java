package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.PrioridadeChamado;
import br.edu.ifrn.chamados.model.StatusChamado;

import java.time.LocalDateTime;
import java.util.List;

public record ChamadoDetalheRespostaDTO(
        Long id,
        String titulo,
        String descricao,
        String local,
        PrioridadeChamado prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        Long categoriaId,
        String categoriaNome,
        Long setorId,
        Long solicitanteId,
        String solicitanteNome,
        Long tecnicoId,
        String tecnicoNome,
        List<InteracaoRespostaDTO> interacoes
) {
}
