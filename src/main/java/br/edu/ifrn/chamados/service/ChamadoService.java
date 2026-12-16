package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.config.PaginacaoConfiguracao;
import br.edu.ifrn.chamados.dto.ChamadoDetalheRespostaDTO;
import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.ResolverChamadoRequest;
import br.edu.ifrn.chamados.exception.ParametroInvalidoException;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.Interacao;
import br.edu.ifrn.chamados.model.PrioridadeChamado;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.InteracaoRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.specification.ChamadoSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ChamadoService {

    private final ChamadoRepository chamados;
    private final CategoriaRepository categorias;
    private final UsuarioRepository usuarios;
    private final InteracaoRepository interacoes;
    private final ChamadoMapper chamadoMapper;
    private final InteracaoMapper interacaoMapper;
    private final UsuarioService usuarioService;

    public ChamadoService(ChamadoRepository chamados, CategoriaRepository categorias,
                          UsuarioRepository usuarios, InteracaoRepository interacoes,
                          ChamadoMapper chamadoMapper, InteracaoMapper interacaoMapper, UsuarioService usuarioService) {
        this.chamados = chamados;
        this.categorias = categorias;
        this.usuarios = usuarios;
        this.interacoes = interacoes;
        this.chamadoMapper = chamadoMapper;
        this.interacaoMapper = interacaoMapper;
        this.usuarioService = usuarioService;
    }

    @PreAuthorize("hasRole('SOLICITANTE')")
    @Transactional
    public ChamadoResponse abrir(ChamadoRequest request, Usuario operador) {
        Usuario solicitante = operadorAtual(operador);
        Chamado chamado = chamadoMapper.toEntity(request);
        chamado.setCategoria(categorias.buscarParaAtualizar(request.categoriaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada.")));
        chamado.setSolicitante(solicitante);
        chamado.setPrioridade(request.prioridade() == null ? PrioridadeChamado.MEDIA : request.prioridade());
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        return chamadoMapper.toResponse(chamados.save(chamado));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<ChamadoResponse> listar(
            StatusChamado status, PrioridadeChamado prioridade, Long setorId, Long categoriaId,
            Long solicitanteId, Long tecnicoId, LocalDateTime dataInicio, LocalDateTime dataFim,
            Pageable pageable, Usuario operador) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new ParametroInvalidoException("A dataInicio não pode ser posterior à dataFim.");
        }
        var filtros = ChamadoSpecifications.comFiltros(status, prioridade, setorId, categoriaId, solicitanteId,
                tecnicoId, dataInicio, dataFim);
        return consultar(ChamadoSpecifications.visivelPara(operador).and(filtros), pageable);
    }

    @Transactional(readOnly = true)
    public ChamadoDetalheRespostaDTO detalhar(Long id, Usuario operador) {
        Chamado chamado = chamados.findById(id).orElseThrow(() -> naoEncontrado(id));
        verificarVisibilidade(chamado, operador);
        var historico = interacaoMapper.toResponseList(interacoes.findByChamadoIdOrderByDataHoraAscIdAsc(id));
        return chamadoMapper.toDetalhe(chamado, historico);
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<ChamadoResponse> listarPorUsuario(Long id, StatusChamado status, Pageable pageable,
                                                               Usuario operador) {
        usuarioService.verificarAcesso(id, operador);
        Usuario alvo = usuarioService.obter(id);
        return consultar(ChamadoSpecifications.visivelPara(operador)
                .and(ChamadoSpecifications.porUsuario(id, alvo.getTipo(), status)), pageable);
    }

    @PreAuthorize("hasRole('TECNICO')")
    @Transactional
    public ChamadoResponse assumir(Long id, Usuario operador) {
        Chamado chamado = paraAtualizar(id);
        Usuario tecnico = operadorAtual(operador);
        verificarVisibilidade(chamado, tecnico);
        exigirStatus(chamado, StatusChamado.ABERTO, "Somente chamados abertos podem ser assumidos.");
        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        return chamadoMapper.toResponse(chamado);
    }

    @PreAuthorize("hasRole('TECNICO')")
    @Transactional
    public ChamadoResponse resolver(Long id, ResolverChamadoRequest request, Usuario operador) {
        Chamado chamado = paraAtualizar(id);
        Usuario tecnico = operadorAtual(operador);
        verificarVisibilidade(chamado, tecnico);
        if (chamado.getTecnico() != null && !atribuidoA(chamado, tecnico)) {
            throw new AccessDeniedException("Somente o técnico atribuído pode resolver o chamado.");
        }
        exigirStatus(chamado, StatusChamado.EM_ATENDIMENTO, "Somente chamados em atendimento podem ser resolvidos.");
        if (!atribuidoA(chamado, tecnico)) {
            throw new AccessDeniedException("Somente o técnico atribuído pode resolver o chamado.");
        }
        chamado.setStatus(StatusChamado.RESOLVIDO);
        chamado.setSolucao(request.solucao().trim());
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamado);
    }

    @PreAuthorize("hasRole('SOLICITANTE')")
    @Transactional
    public ChamadoResponse cancelar(Long id, Usuario operador) {
        Chamado chamado = paraAtualizar(id);
        verificarVisibilidade(chamado, operadorAtual(operador));
        exigirStatus(chamado, StatusChamado.ABERTO, "Somente chamados abertos podem ser cancelados.");
        chamado.setStatus(StatusChamado.CANCELADO);
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamado);
    }

    @PreAuthorize("hasAnyRole('SOLICITANTE', 'TECNICO')")
    @Transactional
    public InteracaoResponse registrarInteracao(Long id, InteracaoRequest request, Usuario operador) {
        Chamado chamado = paraAtualizar(id);
        Usuario autor = operadorAtual(operador);
        verificarVisibilidade(chamado, autor);
        if (autor.getTipo() == TipoUsuario.TECNICO && !atribuidoA(chamado, autor)) {
            throw new AccessDeniedException("Apenas o técnico atribuído pode registrar interações.");
        }
        if (chamado.getStatus() == StatusChamado.RESOLVIDO || chamado.getStatus() == StatusChamado.CANCELADO) {
            throw new RegraNegocioException("Chamados encerrados não podem receber novas interações.");
        }
        Interacao interacao = interacaoMapper.toEntity(request);
        interacao.setChamado(chamado);
        interacao.setAutor(autor);
        interacao.setDataHora(LocalDateTime.now());
        return interacaoMapper.toResponse(interacoes.save(interacao));
    }

    private PaginaRespostaDTO<ChamadoResponse> consultar(Specification<Chamado> filtros, Pageable pageable) {
        PaginacaoConfiguracao.validarOrdenacao(pageable, "id", "titulo", "local", "prioridade", "status",
                "dataAbertura", "dataFechamento", "descricao", "solucao");
        return PaginaRespostaDTO.de(chamados.findAll(filtros, pageable).map(chamadoMapper::toResponse));
    }

    private Usuario operadorAtual(Usuario operador) {
        return usuarios.buscarParaAtualizar(operador.getId())
                .filter(usuario -> usuario.isAtivo() && usuario.getTipo() == operador.getTipo()
                        && usuario.getEmail().equals(operador.getEmail()))
                .orElseThrow(() -> new AccessDeniedException("O usuário não pode executar esta ação."));
    }

    private Chamado paraAtualizar(Long id) {
        return chamados.buscarParaAtualizar(id).orElseThrow(() -> naoEncontrado(id));
    }

    private RecursoNaoEncontradoException naoEncontrado(Long id) {
        return new RecursoNaoEncontradoException("Chamado com id " + id + " não foi encontrado.");
    }

    private void verificarVisibilidade(Chamado chamado, Usuario operador) {
        boolean permitido = switch (operador.getTipo()) {
            case ADMIN -> true;
            case SOLICITANTE -> chamado.getSolicitante().getId().equals(operador.getId());
            case TECNICO -> chamado.getCategoria().getSetor().getId().equals(operador.getSetor().getId());
        };
        if (!permitido) {
            throw new AccessDeniedException("O usuário não possui acesso ao chamado.");
        }
    }

    private boolean atribuidoA(Chamado chamado, Usuario tecnico) {
        return chamado.getTecnico() != null && chamado.getTecnico().getId().equals(tecnico.getId());
    }

    private void exigirStatus(Chamado chamado, StatusChamado esperado, String mensagem) {
        if (chamado.getStatus() != esperado) {
            throw new RegraNegocioException(mensagem);
        }
    }
}
