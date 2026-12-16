package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.model.Setor;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface SetorMapper {

    SetorResponse toResponse(Setor setor);

    List<SetorResponse> toResponseList(List<Setor> setores);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "tecnicos", ignore = true)
    @Mapping(target = "nome", qualifiedByName = "removerEspacos")
    @Mapping(target = "sigla", qualifiedByName = "normalizarSigla")
    Setor toEntity(SetorRequest request);

    @InheritConfiguration(name = "toEntity")
    void update(SetorRequest request, @MappingTarget Setor setor);
}
