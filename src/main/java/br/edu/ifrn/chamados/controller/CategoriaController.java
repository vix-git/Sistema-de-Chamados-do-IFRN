package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.CategoriaEntradaDTO;
import br.edu.ifrn.chamados.dto.CategoriaRespostaDTO;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @PostMapping("/categorias")
    public ResponseEntity<CategoriaRespostaDTO> criar(@Valid @RequestBody CategoriaEntradaDTO entrada) {
        CategoriaRespostaDTO resposta = categoriaService.criar(entrada);
        return ResponseEntity.created(URI.create("/categorias/" + resposta.id())).body(resposta);
    }

    @GetMapping("/categorias")
    public PaginaRespostaDTO<CategoriaRespostaDTO> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) Long setorId,
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return categoriaService.listar(nome, setorId, pageable);
    }

    @GetMapping("/categorias/{id}")
    public CategoriaRespostaDTO buscar(@PathVariable Long id) {
        return categoriaService.buscar(id);
    }

    @PutMapping("/categorias/{id}")
    public CategoriaRespostaDTO atualizar(@PathVariable Long id, @Valid @RequestBody CategoriaEntradaDTO entrada) {
        return categoriaService.atualizar(id, entrada);
    }

    @DeleteMapping("/categorias/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        categoriaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/setores/{id}/categorias")
    public PaginaRespostaDTO<CategoriaRespostaDTO> listarPorSetor(
            @PathVariable Long id,
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return categoriaService.listarPorSetor(id, pageable);
    }
}
