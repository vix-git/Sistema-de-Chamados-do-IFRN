package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.Categoria;
import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.Interacao;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.Usuario;

import java.util.List;

public final class ConversorDTO {

    private ConversorDTO() {
    }

    public static SetorRespostaDTO setor(Setor setor) {
        return new SetorRespostaDTO(setor.getId(), setor.getNome(), setor.getSigla());
    }

    public static CategoriaRespostaDTO categoria(Categoria categoria) {
        Setor setor = categoria.getSetor();
        return new CategoriaRespostaDTO(
                categoria.getId(), categoria.getNome(), categoria.getDescricao(),
                setor.getId(), setor.getNome(), setor.getSigla());
    }

    public static UsuarioRespostaDTO usuario(Usuario usuario) {
        Setor setor = usuario.getSetor();
        return new UsuarioRespostaDTO(
                usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getMatricula(), usuario.getTipo(),
                setor == null ? null : setor.getId(),
                setor == null ? null : setor.getNome(),
                setor == null ? null : setor.getSigla());
    }

    public static ChamadoResumoRespostaDTO chamadoResumo(Chamado chamado) {
        Categoria categoria = chamado.getCategoria();
        Usuario tecnico = chamado.getTecnico();
        return new ChamadoResumoRespostaDTO(
                chamado.getId(), chamado.getTitulo(), chamado.getLocal(), chamado.getPrioridade(), chamado.getStatus(),
                chamado.getDataAbertura(), chamado.getDataFechamento(), categoria.getId(), categoria.getNome(),
                categoria.getSetor().getId(), chamado.getSolicitante().getId(), chamado.getSolicitante().getNome(),
                tecnico == null ? null : tecnico.getId(), tecnico == null ? null : tecnico.getNome());
    }

    public static ChamadoDetalheRespostaDTO chamadoDetalhe(Chamado chamado, List<Interacao> interacoes) {
        Categoria categoria = chamado.getCategoria();
        Usuario tecnico = chamado.getTecnico();
        return new ChamadoDetalheRespostaDTO(
                chamado.getId(), chamado.getTitulo(), chamado.getDescricao(), chamado.getLocal(), chamado.getPrioridade(),
                chamado.getStatus(), chamado.getDataAbertura(), chamado.getDataFechamento(), chamado.getSolucao(),
                categoria.getId(), categoria.getNome(), categoria.getSetor().getId(),
                chamado.getSolicitante().getId(), chamado.getSolicitante().getNome(),
                tecnico == null ? null : tecnico.getId(), tecnico == null ? null : tecnico.getNome(),
                interacoes.stream().map(ConversorDTO::interacao).toList());
    }

    public static InteracaoRespostaDTO interacao(Interacao interacao) {
        return new InteracaoRespostaDTO(interacao.getId(), interacao.getTexto(), interacao.getDataHora(),
                interacao.getAutor().getId(), interacao.getAutor().getNome());
    }
}
