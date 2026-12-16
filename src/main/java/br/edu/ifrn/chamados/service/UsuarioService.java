package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.config.PaginacaoConfiguracao;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.dto.TecnicoRequest;
import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.exception.EmailDuplicadoException;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.security.Senhas;
import br.edu.ifrn.chamados.specification.UsuarioSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final SetorRepository setores;
    private final ChamadoRepository chamados;
    private final UsuarioMapper mapper;
    private final Senhas senhas;

    public UsuarioService(UsuarioRepository usuarios, SetorRepository setores, ChamadoRepository chamados,
                          UsuarioMapper mapper, Senhas senhas) {
        this.usuarios = usuarios;
        this.setores = setores;
        this.chamados = chamados;
        this.mapper = mapper;
        this.senhas = senhas;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        Usuario usuario = mapper.toEntity(request);
        return cadastrar(usuario, TipoUsuario.SOLICITANTE, request.senha());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UsuarioResponse criarTecnico(TecnicoRequest request) {
        Usuario tecnico = mapper.toEntity(request);
        tecnico.setSetor(obterSetor(request.setorId()));
        return cadastrar(tecnico, TipoUsuario.TECNICO, request.senha());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public PaginaRespostaDTO<UsuarioResponse> listar(String nome, TipoUsuario tipo, Long setorId, Pageable pageable) {
        PaginacaoConfiguracao.validarOrdenacao(pageable, "id", "nome", "email", "matricula", "tipo", "ativo");
        return PaginaRespostaDTO.de(usuarios.findAll(
                UsuarioSpecifications.comFiltros(nome, tipo, setorId), pageable).map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id, Usuario operador) {
        verificarAcesso(id, operador);
        return mapper.toResponse(obter(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioRequest request) {
        Usuario tecnico = obterTecnicoParaAtualizar(id);
        if (request.setorId() != null && !tecnico.getSetor().getId().equals(request.setorId())) {
            if (chamados.existsByTecnicoId(id)) {
                throw new RegraNegocioException("Não é possível transferir um técnico com chamados vinculados.");
            }
            tecnico.setSetor(obterSetor(request.setorId()));
        }
        mapper.update(request, tecnico);
        if (usuarios.existsByEmailIgnoreCaseAndIdNot(tecnico.getEmail(), id)) {
            throw new EmailDuplicadoException(tecnico.getEmail());
        }
        if (request.senha() != null) {
            tecnico.setSenha(senhas.codificar(request.senha()));
        }
        return mapper.toResponse(tecnico);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UsuarioResponse desativar(Long id) {
        Usuario tecnico = obterTecnicoParaAtualizar(id);
        tecnico.setAtivo(false);
        return mapper.toResponse(tecnico);
    }

    public void verificarAcesso(Long id, Usuario operador) {
        if (operador.getTipo() != TipoUsuario.ADMIN && !operador.getId().equals(id)) {
            throw new AccessDeniedException("O usuário não possui acesso a este cadastro.");
        }
    }

    Usuario obter(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário com id " + id + " não foi encontrado."));
    }

    private UsuarioResponse cadastrar(Usuario usuario, TipoUsuario tipo, String senha) {
        if (usuarios.existsByEmailIgnoreCase(usuario.getEmail())) {
            throw new EmailDuplicadoException(usuario.getEmail());
        }
        usuario.setTipo(tipo);
        usuario.setSenha(senhas.codificar(senha));
        usuario.setAtivo(true);
        return mapper.toResponse(usuarios.save(usuario));
    }

    private Usuario obterTecnicoParaAtualizar(Long id) {
        Usuario usuario = usuarios.buscarParaAtualizar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário com id " + id + " não foi encontrado."));
        if (usuario.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("A operação só é permitida para técnicos.");
        }
        return usuario;
    }

    private Setor obterSetor(Long id) {
        return setores.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor com id " + id + " não foi encontrado."));
    }
}
