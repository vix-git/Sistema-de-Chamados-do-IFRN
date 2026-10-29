package br.edu.ifrn.chamados.specification;

import br.edu.ifrn.chamados.model.Categoria;
import org.springframework.data.jpa.domain.Specification;

public final class CategoriaSpecifications {

    private CategoriaSpecifications() {
    }

    public static Specification<Categoria> comFiltros(String nome, Long setorId) {
        return (root, query, builder) -> builder.and(
                nome == null || nome.isBlank()
                        ? builder.conjunction()
                        : builder.like(builder.lower(root.get("nome")), "%" + nome.trim().toLowerCase() + "%"),
                setorId == null ? builder.conjunction() : builder.equal(root.get("setor").get("id"), setorId)
        );
    }
}
