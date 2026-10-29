package br.edu.ifrn.chamados.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PaginaRespostaDTO<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas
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
