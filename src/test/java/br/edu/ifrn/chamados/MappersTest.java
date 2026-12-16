package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.dto.CategoriaRequest;
import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.mapper.CategoriaMapper;
import br.edu.ifrn.chamados.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.mapper.SetorMapper;
import br.edu.ifrn.chamados.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.model.TipoUsuario;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MappersTest {

    @Test
    void converteListasERecebeApenasOsCamposPermitidos() {
        var setores = Mappers.getMapper(SetorMapper.class);
        var categorias = Mappers.getMapper(CategoriaMapper.class);
        var chamados = Mappers.getMapper(ChamadoMapper.class);
        var interacoes = Mappers.getMapper(InteracaoMapper.class);

        var setor = setores.toEntity(new SetorRequest(" Tecnologia ", " ti "));
        assertThat(setores.toResponseList(List.of(setor)).getFirst().sigla()).isEqualTo("TI");

        var categoria = categorias.toEntity(new CategoriaRequest("Rede", "Descrição", 1L));
        assertThat(categoria.getSetor()).isNull();
        categoria.setSetor(setor);
        assertThat(categorias.toResponse(categoria).setorNome()).isEqualTo("Tecnologia");

        var chamado = chamados.toEntity(new ChamadoRequest("Título", "Descrição", "Local", 1L, null));
        assertThat(chamado.getId()).isNull();
        assertThat(chamado.getStatus()).isNull();
        assertThat(chamado.getDataAbertura()).isNull();
        assertThat(chamado.getSolicitante()).isNull();
        chamado.setCategoria(categoria);
        assertThat(chamados.toResponseList(List.of(chamado)).getFirst().categoriaNome()).isEqualTo("Rede");

        var interacao = interacoes.toEntity(new InteracaoRequest(" Mensagem "));
        assertThat(interacao.getAutor()).isNull();
        assertThat(interacoes.toResponseList(List.of(interacao)).getFirst().texto()).isEqualTo("Mensagem");
    }

    @Test
    void atualizacaoParcialPreservaCamposOmitidosEProtegidos() {
        var mapper = Mappers.getMapper(UsuarioMapper.class);
        var usuario = mapper.toEntity(new RegistroRequest("Aluno", "ALUNO@example.test", "senha-ficticia", "123"));
        assertThat(usuario.getSenha()).isNull();
        usuario.setAtivo(true);
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        usuario.setSenha("hash preservado pelo mapper");

        mapper.update(new UsuarioRequest("Nome atualizado", null, null, "novo valor de entrada", null), usuario);

        var resposta = mapper.toResponse(usuario);
        assertThat(resposta.nome()).isEqualTo("Nome atualizado");
        assertThat(resposta.email()).isEqualTo("aluno@example.test");
        assertThat(resposta.matricula()).isEqualTo("123");
        assertThat(resposta.ativo()).isTrue();
        assertThat(resposta.tipo()).isEqualTo(TipoUsuario.SOLICITANTE);
        assertThat(usuario.getSenha()).isEqualTo("hash preservado pelo mapper");
    }
}
