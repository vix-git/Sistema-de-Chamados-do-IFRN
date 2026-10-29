package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.ConversorDTO;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.UsuarioEntradaDTO;
import br.edu.ifrn.chamados.dto.UsuarioRespostaDTO;
import br.edu.ifrn.chamados.exception.EmailDuplicadoException;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.specification.UsuarioSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SetorRepository setorRepository;

    public UsuarioService(UsuarioRepository usuarioRepository, SetorRepository setorRepository) {
        this.usuarioRepository = usuarioRepository;
        this.setorRepository = setorRepository;
    }

    @Transactional
    public UsuarioRespostaDTO criar(UsuarioEntradaDTO entrada) {
        String email = normalizarEmail(entrada.email());
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailDuplicadoException(email);
        }
        Usuario usuario = new Usuario();
        preencher(usuario, entrada, email);
        return ConversorDTO.usuario(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<UsuarioRespostaDTO> listar(
            String nome, TipoUsuario tipo, Long setorId, Pageable pageable) {
        return PaginaRespostaDTO.de(usuarioRepository.findAll(UsuarioSpecifications.comFiltros(nome, tipo, setorId), pageable)
                .map(ConversorDTO::usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioRespostaDTO buscar(Long id) {
        return ConversorDTO.usuario(obter(id));
    }

    @Transactional
    public UsuarioRespostaDTO atualizar(Long id, UsuarioEntradaDTO entrada) {
        Usuario usuario = obter(id);
        String email = normalizarEmail(entrada.email());
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new EmailDuplicadoException(email);
        }
        preencher(usuario, entrada, email);
        return ConversorDTO.usuario(usuarioRepository.save(usuario));
    }

    Usuario obter(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário com id " + id + " não foi encontrado."));
    }

    private void preencher(Usuario usuario, UsuarioEntradaDTO entrada, String email) {
        usuario.setNome(entrada.nome().trim());
        usuario.setEmail(email);
        usuario.setMatricula(entrada.matricula().trim());
        usuario.setTipo(entrada.tipo());
        if (entrada.tipo() == TipoUsuario.TECNICO) {
            if (entrada.setorId() == null) {
                throw new RegraNegocioException("O setorId é obrigatório para usuários do tipo TECNICO.");
            }
            usuario.setSetor(obterSetor(entrada.setorId()));
        } else {
            usuario.setSetor(null);
        }
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }

    private Setor obterSetor(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor com id " + id + " não foi encontrado."));
    }
}
