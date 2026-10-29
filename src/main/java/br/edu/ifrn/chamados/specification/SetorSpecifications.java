package br.edu.ifrn.chamados.specification;

import br.edu.ifrn.chamados.model.Setor;
import org.springframework.data.jpa.domain.Specification;

public final class SetorSpecifications {

    private SetorSpecifications() {
    }

    public static Specification<Setor> comNome(String nome) {
        return (root, query, builder) -> nome == null || nome.isBlank()
                ? builder.conjunction()
                : builder.like(builder.lower(root.get("nome")), "%" + nome.trim().toLowerCase() + "%");
    }
}
