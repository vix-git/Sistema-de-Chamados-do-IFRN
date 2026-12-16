package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.CategoriaRequest;
import br.edu.ifrn.chamados.dto.CategoriaResponse;
import br.edu.ifrn.chamados.mapper.CategoriaMapper;
import br.edu.ifrn.chamados.config.PaginacaoConfiguracao;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.model.Categoria;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.specification.CategoriaSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final CategoriaMapper mapper;
    private final SetorRepository setorRepository;
    private final ChamadoRepository chamadoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, SetorRepository setorRepository,
                            ChamadoRepository chamadoRepository, CategoriaMapper mapper) {
        this.mapper = mapper;
        this.categoriaRepository = categoriaRepository;
        this.setorRepository = setorRepository;
        this.chamadoRepository = chamadoRepository;
    }

    @Transactional
    public CategoriaResponse criar(CategoriaRequest entrada) {
        Categoria categoria = mapper.toEntity(entrada);
        categoria.setSetor(obterSetor(entrada.setorId()));
        return mapper.toResponse(categoriaRepository.save(categoria));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<CategoriaResponse> listar(String nome, Long setorId, Pageable pageable) {
        PaginacaoConfiguracao.validarOrdenacao(pageable, "id", "nome", "descricao");
        return PaginaRespostaDTO.de(categoriaRepository.findAll(CategoriaSpecifications.comFiltros(nome, setorId), pageable)
                .map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public CategoriaResponse buscar(Long id) {
        return mapper.toResponse(obter(id));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<CategoriaResponse> listarPorSetor(Long setorId, String nome, Pageable pageable) {
        obterSetor(setorId);
        return listar(nome, setorId, pageable);
    }

    @Transactional
    public CategoriaResponse atualizar(Long id, CategoriaRequest entrada) {
        Categoria categoria = categoriaRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
        if (!categoria.getSetor().getId().equals(entrada.setorId())) {
            if (chamadoRepository.existsByCategoriaId(id)) {
                throw new RegraNegocioException("Não é possível transferir uma categoria com chamados vinculados.");
            }
            categoria.setSetor(obterSetor(entrada.setorId()));
        }
        mapper.update(entrada, categoria);
        return mapper.toResponse(categoriaRepository.save(categoria));
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = obter(id);
        if (chamadoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Não é possível excluir a categoria pois existem chamados vinculados a ela.");
        }
        categoriaRepository.delete(categoria);
    }

    Categoria obter(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria com id " + id + " não foi encontrada."));
    }

    private Setor obterSetor(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor com id " + id + " não foi encontrado."));
    }
}
