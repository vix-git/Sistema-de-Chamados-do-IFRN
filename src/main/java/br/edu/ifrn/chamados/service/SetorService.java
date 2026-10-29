package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.ConversorDTO;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.SetorEntradaDTO;
import br.edu.ifrn.chamados.dto.SetorRespostaDTO;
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
    private final CategoriaRepository categoriaRepository;
    private final ChamadoRepository chamadoRepository;
    private final UsuarioRepository usuarioRepository;

    public SetorService(SetorRepository setorRepository, CategoriaRepository categoriaRepository,
                        ChamadoRepository chamadoRepository, UsuarioRepository usuarioRepository) {
        this.setorRepository = setorRepository;
        this.categoriaRepository = categoriaRepository;
        this.chamadoRepository = chamadoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public SetorRespostaDTO criar(SetorEntradaDTO entrada) {
        String sigla = entrada.sigla().trim().toUpperCase();
        if (setorRepository.existsBySiglaIgnoreCase(sigla)) {
            throw new RegraNegocioException("Já existe um setor cadastrado com esta sigla.");
        }
        Setor setor = new Setor();
        setor.setNome(entrada.nome().trim());
        setor.setSigla(sigla);
        return ConversorDTO.setor(setorRepository.save(setor));
    }

    @Transactional(readOnly = true)
    public PaginaRespostaDTO<SetorRespostaDTO> listar(String nome, Pageable pageable) {
        return PaginaRespostaDTO.de(setorRepository.findAll(SetorSpecifications.comNome(nome), pageable)
                .map(ConversorDTO::setor));
    }

    @Transactional(readOnly = true)
    public SetorRespostaDTO buscar(Long id) {
        return ConversorDTO.setor(obter(id));
    }

    @Transactional
    public SetorRespostaDTO atualizar(Long id, SetorEntradaDTO entrada) {
        Setor setor = obter(id);
        String sigla = entrada.sigla().trim().toUpperCase();
        if (setorRepository.existsBySiglaIgnoreCaseAndIdNot(sigla, id)) {
            throw new RegraNegocioException("Já existe um setor cadastrado com esta sigla.");
        }
        setor.setNome(entrada.nome().trim());
        setor.setSigla(sigla);
        return ConversorDTO.setor(setorRepository.save(setor));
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
