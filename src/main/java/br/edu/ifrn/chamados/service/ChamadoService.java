package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.AssumirChamadoEntradaDTO;
import br.edu.ifrn.chamados.dto.CancelarChamadoEntradaDTO;
import br.edu.ifrn.chamados.dto.ChamadoAberturaEntradaDTO;
import br.edu.ifrn.chamados.dto.ChamadoDetalheRespostaDTO;
import br.edu.ifrn.chamados.dto.ChamadoResumoRespostaDTO;
import br.edu.ifrn.chamados.dto.ConversorDTO;
import br.edu.ifrn.chamados.dto.InteracaoEntradaDTO;
import br.edu.ifrn.chamados.dto.InteracaoRespostaDTO;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.ResolverChamadoEntradaDTO;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.model.Categoria;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ChamadoService {

    private final ChamadoRepository chamadoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final InteracaoRepository interacaoRepository;

    public ChamadoService(ChamadoRepository chamadoRepository, CategoriaRepository categoriaRepository,
                           UsuarioRepository usuarioRepository, InteracaoRepository interacaoRepository) {
        this.chamadoRepository = chamadoRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.interacaoRepository = interacaoRepository;
    }

    @Transactional
    public ChamadoResumoRespostaDTO abrir(ChamadoAberturaEntradaDTO entrada) {
        Usuario solicitante = obterUsuario(entrada.solicitanteId());
        if (solicitante.getTipo() != TipoUsuario.SOLICITANTE) {
            throw new RegraNegocioException("Somente usuários do tipo SOLICITANTE podem abrir chamados.");
        }

        Chamado chamado = new Chamado();
        chamado.setTitulo(entrada.titulo().trim());
        chamado.setDescricao(entrada.descricao().trim());
        chamado.setLocal(entrada.local().trim());
        chamado.setCategoria(obterCategoria(entrada.categoriaId()));
        chamado.setSolicitante(solicitante);
        chamado.setPrioridade(entrada.prioridade() == null ? PrioridadeChamado.MEDIA : entrada.prioridade());
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        return ConversorDTO.chamadoResumo(chamadoRepository.save(chamado));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<ChamadoResumoRespostaDTO> listar(
            StatusChamado status, PrioridadeChamado prioridade, Long setorId, Long categoriaId,
            Long solicitanteId, Long tecnicoId, LocalDateTime dataInicio, LocalDateTime dataFim, Pageable pageable) {
        validarIntervaloDatas(dataInicio, dataFim);
        return PaginaRespostaDTO.de(chamadoRepository.findAll(
                ChamadoSpecifications.comFiltros(status, prioridade, setorId, categoriaId, solicitanteId,
                        tecnicoId, dataInicio, dataFim), pageable).map(ConversorDTO::chamadoResumo));
    }

    @Transactional(readOnly = true)
    public ChamadoDetalheRespostaDTO detalhar(Long id) {
        Chamado chamado = obter(id);
        return ConversorDTO.chamadoDetalhe(chamado, interacaoRepository.findByChamadoIdOrderByDataHoraAsc(id));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<ChamadoResumoRespostaDTO> listarPorUsuario(
            Long usuarioId, StatusChamado status, Pageable pageable) {
        Usuario usuario = obterUsuario(usuarioId);
        boolean solicitante = usuario.getTipo() == TipoUsuario.SOLICITANTE;
        return PaginaRespostaDTO.de(chamadoRepository.findAll(
                ChamadoSpecifications.porUsuario(usuarioId, solicitante, status), pageable)
                .map(ConversorDTO::chamadoResumo));
    }

    @Transactional
    public ChamadoResumoRespostaDTO assumir(Long id, AssumirChamadoEntradaDTO entrada) {
        Chamado chamado = obter(id);
        if (chamado.getStatus() != StatusChamado.ABERTO) {
            throw new RegraNegocioException("Somente chamados com status ABERTO podem ser assumidos.");
        }

        Usuario tecnico = obterUsuario(entrada.tecnicoId());
        if (tecnico.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("Somente usuários do tipo TECNICO podem assumir chamados.");
        }
        if (tecnico.getSetor() == null || !tecnico.getSetor().getId().equals(chamado.getCategoria().getSetor().getId())) {
            throw new RegraNegocioException("O técnico não pertence ao setor responsável por esta categoria.");
        }

        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        return ConversorDTO.chamadoResumo(chamadoRepository.save(chamado));
    }

    @Transactional
    public ChamadoResumoRespostaDTO resolver(Long id, ResolverChamadoEntradaDTO entrada) {
        Chamado chamado = obter(id);
        validarNaoEncerrado(chamado);
        if (chamado.getStatus() != StatusChamado.EM_ATENDIMENTO) {
            throw new RegraNegocioException("Somente chamados em atendimento podem ser resolvidos.");
        }

        Usuario tecnico = obterUsuario(entrada.tecnicoId());
        if (chamado.getTecnico() == null || !chamado.getTecnico().getId().equals(tecnico.getId())) {
            throw new RegraNegocioException("Somente o técnico atribuído ao chamado pode resolvê-lo.");
        }

        chamado.setStatus(StatusChamado.RESOLVIDO);
        chamado.setSolucao(entrada.solucao().trim());
        chamado.setDataFechamento(LocalDateTime.now());
        return ConversorDTO.chamadoResumo(chamadoRepository.save(chamado));
    }

    @Transactional
    public ChamadoResumoRespostaDTO cancelar(Long id, CancelarChamadoEntradaDTO entrada) {
        Chamado chamado = obter(id);
        validarNaoEncerrado(chamado);
        if (chamado.getStatus() != StatusChamado.ABERTO) {
            throw new RegraNegocioException("Somente chamados com status ABERTO podem ser cancelados.");
        }

        Usuario solicitante = obterUsuario(entrada.solicitanteId());
        if (!chamado.getSolicitante().getId().equals(solicitante.getId())) {
            throw new RegraNegocioException("Somente o solicitante que abriu o chamado pode cancelá-lo.");
        }

        chamado.setStatus(StatusChamado.CANCELADO);
        chamado.setDataFechamento(LocalDateTime.now());
        return ConversorDTO.chamadoResumo(chamadoRepository.save(chamado));
    }

    @Transactional
    public InteracaoRespostaDTO registrarInteracao(Long id, InteracaoEntradaDTO entrada) {
        Chamado chamado = obter(id);
        validarNaoEncerrado(chamado);
        Usuario autor = obterUsuario(entrada.autorId());
        boolean eSolicitante = chamado.getSolicitante().getId().equals(autor.getId());
        boolean eTecnicoAtribuido = chamado.getTecnico() != null && chamado.getTecnico().getId().equals(autor.getId());
        if (!eSolicitante && !eTecnicoAtribuido) {
            throw new RegraNegocioException("Apenas o solicitante ou o técnico atribuído podem registrar interações.");
        }

        Interacao interacao = new Interacao();
        interacao.setChamado(chamado);
        interacao.setAutor(autor);
        interacao.setTexto(entrada.texto().trim());
        interacao.setDataHora(LocalDateTime.now());
        return ConversorDTO.interacao(interacaoRepository.save(interacao));
    }

    private Chamado obter(Long id) {
        return chamadoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado com id " + id + " não foi encontrado."));
    }

    private Categoria obterCategoria(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria com id " + id + " não foi encontrada."));
    }

    private Usuario obterUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário com id " + id + " não foi encontrado."));
    }

    private void validarNaoEncerrado(Chamado chamado) {
        if (chamado.getStatus() == StatusChamado.RESOLVIDO || chamado.getStatus() == StatusChamado.CANCELADO) {
            throw new RegraNegocioException("Chamados encerrados não podem receber alterações ou novas interações.");
        }
    }

    private void validarIntervaloDatas(LocalDateTime dataInicio, LocalDateTime dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new RegraNegocioException("A dataInicio não pode ser posterior à dataFim.");
        }
    }
}
