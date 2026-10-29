package br.edu.ifrn.chamados.dto;

public record CategoriaRespostaDTO(
        Long id,
        String nome,
        String descricao,
        Long setorId,
        String setorNome,
        String setorSigla
) {
}
