package br.edu.ifrn.chamados.specification;

import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import org.springframework.data.jpa.domain.Specification;

public final class UsuarioSpecifications {

    private UsuarioSpecifications() {
    }

    public static Specification<Usuario> comFiltros(String nome, TipoUsuario tipo, Long setorId) {
        return (root, query, builder) -> builder.and(
                nome == null || nome.isBlank()
                        ? builder.conjunction()
                        : builder.like(builder.lower(root.get("nome")), "%" + nome.trim().toLowerCase() + "%"),
                tipo == null ? builder.conjunction() : builder.equal(root.get("tipo"), tipo),
                setorId == null ? builder.conjunction() : builder.equal(root.get("setor").get("id"), setorId)
        );
    }
}
