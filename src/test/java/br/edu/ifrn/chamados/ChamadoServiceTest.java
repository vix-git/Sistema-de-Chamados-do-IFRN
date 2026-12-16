package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.model.Categoria;
import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.PrioridadeChamado;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.InteracaoRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.service.ChamadoService;
import br.edu.ifrn.chamados.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChamadoServiceTest {

    @Mock ChamadoRepository chamados;
    @Mock CategoriaRepository categorias;
    @Mock UsuarioRepository usuarios;
    @Mock InteracaoRepository interacoes;
    @Mock UsuarioService usuarioService;

    @Test
    void aberturaPreencheCamposControladosPeloServico() {
        var service = new ChamadoService(chamados, categorias, usuarios, interacoes,
                Mappers.getMapper(ChamadoMapper.class), Mappers.getMapper(InteracaoMapper.class), usuarioService);
        var solicitante = new Usuario();
        ReflectionTestUtils.setField(solicitante, "id", 1L);
        solicitante.setEmail("aluno@example.test");
        solicitante.setTipo(TipoUsuario.SOLICITANTE);
        solicitante.setAtivo(true);
        when(usuarios.buscarParaAtualizar(1L)).thenReturn(Optional.of(solicitante));

        var categoria = new Categoria();
        categoria.setSetor(new Setor());
        when(categorias.buscarParaAtualizar(2L)).thenReturn(Optional.of(categoria));
        when(chamados.save(any(Chamado.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var resposta = service.abrir(new ChamadoRequest(" Título ", "Descrição", "Local", 2L, null), solicitante);

        assertThat(resposta.status()).isEqualTo(StatusChamado.ABERTO);
        assertThat(resposta.prioridade()).isEqualTo(PrioridadeChamado.MEDIA);
        assertThat(resposta.dataAbertura()).isNotNull();
        assertThat(resposta.solicitanteId()).isEqualTo(1L);
        assertThat(resposta.tecnicoId()).isNull();
        assertThat(resposta.titulo()).isEqualTo("Título");
    }
}
