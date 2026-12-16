package br.edu.ifrn.chamados.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PaginaRespostaDTO<T>(
        List<T> content,
        int number,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PaginaRespostaDTO<T> de(Page<T> pagina) {
        return new PaginaRespostaDTO<>(
                pagina.getContent(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages()
        );
    }
}
