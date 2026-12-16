package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.mapper.SetorMapper;
import br.edu.ifrn.chamados.mapper.TextoMapper;
import br.edu.ifrn.chamados.config.PaginacaoConfiguracao;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.specification.SetorSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SetorService {

    private final SetorRepository setorRepository;
    private final SetorMapper mapper;
    private final CategoriaRepository categoriaRepository;
    private final ChamadoRepository chamadoRepository;
    private final UsuarioRepository usuarioRepository;

    public SetorService(SetorRepository setorRepository, CategoriaRepository categoriaRepository,
                        ChamadoRepository chamadoRepository, UsuarioRepository usuarioRepository, SetorMapper mapper) {
        this.mapper = mapper;
        this.setorRepository = setorRepository;
        this.categoriaRepository = categoriaRepository;
        this.chamadoRepository = chamadoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public SetorResponse criar(SetorRequest entrada) {
        String sigla = TextoMapper.normalizarSigla(entrada.sigla());
        if (setorRepository.existsBySiglaIgnoreCase(sigla)) {
            throw new RegraNegocioException("Já existe um setor cadastrado com esta sigla.");
        }
        Setor setor = mapper.toEntity(entrada);
        return mapper.toResponse(setorRepository.save(setor));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<SetorResponse> listar(String nome, Pageable pageable) {
        PaginacaoConfiguracao.validarOrdenacao(pageable, "id", "nome", "sigla");
        return PaginaRespostaDTO.de(setorRepository.findAll(SetorSpecifications.comNome(nome), pageable)
                .map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public SetorResponse buscar(Long id) {
        return mapper.toResponse(obter(id));
    }

    @Transactional
    public SetorResponse atualizar(Long id, SetorRequest entrada) {
        Setor setor = obter(id);
        String sigla = TextoMapper.normalizarSigla(entrada.sigla());
        if (setorRepository.existsBySiglaIgnoreCaseAndIdNot(sigla, id)) {
            throw new RegraNegocioException("Já existe um setor cadastrado com esta sigla.");
        }
        mapper.update(entrada, setor);
        return mapper.toResponse(setorRepository.save(setor));
    }

    @Transactional
    public void excluir(Long id) {
        Setor setor = obter(id);
        if (chamadoRepository.existsByCategoriaSetorId(id)) {
            throw new RegraNegocioException("Não é possível excluir o setor pois existem chamados vinculados às suas categorias.");
        }
        if (categoriaRepository.existsBySetorId(id)) {
            throw new RegraNegocioException("Não é possível excluir o setor pois existem categorias vinculadas a ele.");
        }
        if (usuarioRepository.existsBySetorId(id)) {
            throw new RegraNegocioException("Não é possível excluir o setor pois existem técnicos vinculados a ele.");
        }
        setorRepository.delete(setor);
    }

    Setor obter(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor com id " + id + " não foi encontrado."));
    }
}
