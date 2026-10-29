package br.edu.ifrn.chamados.specification;

import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.PrioridadeChamado;
import br.edu.ifrn.chamados.model.StatusChamado;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;

public final class ChamadoSpecifications {

    private ChamadoSpecifications() {
    }

    public static Specification<Chamado> comFiltros(
            StatusChamado status,
            PrioridadeChamado prioridade,
            Long setorId,
            Long categoriaId,
            Long solicitanteId,
            Long tecnicoId,
            LocalDateTime dataInicio,
            LocalDateTime dataFim
    ) {
        return (root, query, builder) -> builder.and(
                status == null ? builder.conjunction() : builder.equal(root.get("status"), status),
                prioridade == null ? builder.conjunction() : builder.equal(root.get("prioridade"), prioridade),
                setorId == null ? builder.conjunction() : builder.equal(root.get("categoria").get("setor").get("id"), setorId),
                categoriaId == null ? builder.conjunction() : builder.equal(root.get("categoria").get("id"), categoriaId),
                solicitanteId == null ? builder.conjunction() : builder.equal(root.get("solicitante").get("id"), solicitanteId),
                tecnicoId == null ? builder.conjunction() : builder.equal(root.get("tecnico").get("id"), tecnicoId),
                dataInicio == null ? builder.conjunction() : builder.greaterThanOrEqualTo(root.get("dataAbertura"), dataInicio),
                dataFim == null ? builder.conjunction() : builder.lessThanOrEqualTo(root.get("dataAbertura"), dataFim)
        );
    }

    public static Specification<Chamado> porUsuario(Long usuarioId, boolean solicitante, StatusChamado status) {
        return (root, query, builder) -> builder.and(
                builder.equal(root.get(solicitante ? "solicitante" : "tecnico").get("id"), usuarioId),
                status == null ? builder.conjunction() : builder.equal(root.get("status"), status)
        );
    }
}
