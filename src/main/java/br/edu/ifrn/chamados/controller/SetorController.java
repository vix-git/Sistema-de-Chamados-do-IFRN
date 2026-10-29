package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.SetorEntradaDTO;
import br.edu.ifrn.chamados.dto.SetorRespostaDTO;
import br.edu.ifrn.chamados.service.SetorService;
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
@RequestMapping("/setores")
public class SetorController {

    private final SetorService setorService;

    public SetorController(SetorService setorService) {
        this.setorService = setorService;
    }

    @PostMapping
    public ResponseEntity<SetorRespostaDTO> criar(@Valid @RequestBody SetorEntradaDTO entrada) {
        SetorRespostaDTO resposta = setorService.criar(entrada);
        return ResponseEntity.created(URI.create("/setores/" + resposta.id())).body(resposta);
    }

    @GetMapping
    public PaginaRespostaDTO<SetorRespostaDTO> listar(
            @RequestParam(required = false) String nome,
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return setorService.listar(nome, pageable);
    }

    @GetMapping("/{id}")
    public SetorRespostaDTO buscar(@PathVariable Long id) {
        return setorService.buscar(id);
    }

    @PutMapping("/{id}")
    public SetorRespostaDTO atualizar(@PathVariable Long id, @Valid @RequestBody SetorEntradaDTO entrada) {
        return setorService.atualizar(id, entrada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        setorService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
