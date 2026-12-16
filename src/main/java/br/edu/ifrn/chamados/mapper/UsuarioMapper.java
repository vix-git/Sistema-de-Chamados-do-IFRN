package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.dto.TecnicoRequest;
import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.model.Usuario;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface UsuarioMapper {

    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    @Mapping(target = "setorSigla", source = "setor.sigla")
    UsuarioResponse toResponse(Usuario usuario);

    @DadosCadastrais
    Usuario toEntity(RegistroRequest request);

    @DadosCadastrais
    Usuario toEntity(TecnicoRequest request);

    @DadosCadastrais
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(UsuarioRequest request, @MappingTarget Usuario usuario);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "chamadosAbertos", ignore = true)
    @Mapping(target = "chamadosAtribuidos", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    @Mapping(target = "nome", qualifiedByName = "removerEspacos")
    @Mapping(target = "matricula", qualifiedByName = "removerEspacos")
    @Mapping(target = "email", qualifiedByName = "normalizarEmail")
    @interface DadosCadastrais {
    }
}
