package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.ChamadoDetalheRespostaDTO;
import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.model.Chamado;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface ChamadoMapper {

    @RelacionamentosAchatados
    ChamadoResponse toResponse(Chamado chamado);

    List<ChamadoResponse> toResponseList(List<Chamado> chamados);

    @RelacionamentosAchatados
    @Mapping(target = "interacoes", source = "historico")
    ChamadoDetalheRespostaDTO toDetalhe(Chamado chamado, List<InteracaoResponse> historico);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "solucao", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    @Mapping(target = "titulo", qualifiedByName = "removerEspacos")
    @Mapping(target = "descricao", qualifiedByName = "removerEspacos")
    @Mapping(target = "local", qualifiedByName = "removerEspacos")
    Chamado toEntity(ChamadoRequest request);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "categoriaId", source = "chamado.categoria.id")
    @Mapping(target = "categoriaNome", source = "chamado.categoria.nome")
    @Mapping(target = "setorId", source = "chamado.categoria.setor.id")
    @Mapping(target = "solicitanteId", source = "chamado.solicitante.id")
    @Mapping(target = "solicitanteNome", source = "chamado.solicitante.nome")
    @Mapping(target = "tecnicoId", source = "chamado.tecnico.id")
    @Mapping(target = "tecnicoNome", source = "chamado.tecnico.nome")
    @interface RelacionamentosAchatados {
    }
}
