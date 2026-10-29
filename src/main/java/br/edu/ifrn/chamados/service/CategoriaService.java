package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.CategoriaEntradaDTO;
import br.edu.ifrn.chamados.dto.CategoriaRespostaDTO;
import br.edu.ifrn.chamados.dto.ConversorDTO;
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
    private final SetorRepository setorRepository;
    private final ChamadoRepository chamadoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, SetorRepository setorRepository,
                            ChamadoRepository chamadoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.setorRepository = setorRepository;
        this.chamadoRepository = chamadoRepository;
    }

    @Transactional
    public CategoriaRespostaDTO criar(CategoriaEntradaDTO entrada) {
        Categoria categoria = new Categoria();
        preencher(categoria, entrada);
        return ConversorDTO.categoria(categoriaRepository.save(categoria));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<CategoriaRespostaDTO> listar(String nome, Long setorId, Pageable pageable) {
        return PaginaRespostaDTO.de(categoriaRepository.findAll(CategoriaSpecifications.comFiltros(nome, setorId), pageable)
                .map(ConversorDTO::categoria));
    }

    @Transactional(readOnly = true)
    public CategoriaRespostaDTO buscar(Long id) {
        return ConversorDTO.categoria(obter(id));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<CategoriaRespostaDTO> listarPorSetor(Long setorId, Pageable pageable) {
        obterSetor(setorId);
        return listar(null, setorId, pageable);
    }

    @Transactional
    public CategoriaRespostaDTO atualizar(Long id, CategoriaEntradaDTO entrada) {
        Categoria categoria = obter(id);
        preencher(categoria, entrada);
        return ConversorDTO.categoria(categoriaRepository.save(categoria));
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

    private void preencher(Categoria categoria, CategoriaEntradaDTO entrada) {
        categoria.setNome(entrada.nome().trim());
        categoria.setDescricao(entrada.descricao().trim());
        categoria.setSetor(obterSetor(entrada.setorId()));
    }

    private Setor obterSetor(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor com id " + id + " não foi encontrado."));
    }
}
