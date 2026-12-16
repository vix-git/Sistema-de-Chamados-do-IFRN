package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.CategoriaRequest;
import br.edu.ifrn.chamados.dto.CategoriaResponse;
import br.edu.ifrn.chamados.model.Categoria;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface CategoriaMapper {

    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    @Mapping(target = "setorSigla", source = "setor.sigla")
    CategoriaResponse toResponse(Categoria categoria);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "chamados", ignore = true)
    @Mapping(target = "nome", qualifiedByName = "removerEspacos")
    @Mapping(target = "descricao", qualifiedByName = "removerEspacos")
    Categoria toEntity(CategoriaRequest request);

    @InheritConfiguration(name = "toEntity")
    void update(CategoriaRequest request, @MappingTarget Categoria categoria);
}
