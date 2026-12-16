package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoDetalheRespostaDTO;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.ResolverChamadoRequest;
import br.edu.ifrn.chamados.model.PrioridadeChamado;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.service.ChamadoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDateTime;

@RestController
@RequestMapping
public class ChamadoController {

    private final ChamadoService chamadoService;

    public ChamadoController(ChamadoService chamadoService) {
        this.chamadoService = chamadoService;
    }

    @PostMapping("/chamados")
    public ResponseEntity<ChamadoResponse> abrir(@Valid @RequestBody ChamadoRequest entrada,
                                                       @AuthenticationPrincipal Usuario operador) {
        ChamadoResponse resposta = chamadoService.abrir(entrada, operador);
        return ResponseEntity.created(URI.create("/chamados/" + resposta.id())).body(resposta);
    }

    @GetMapping("/chamados")
    public PaginaRespostaDTO<ChamadoResponse> listar(
            @RequestParam(required = false) StatusChamado status,
            @RequestParam(required = false) PrioridadeChamado prioridade,
            @RequestParam(required = false) Long setorId,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long solicitanteId,
            @RequestParam(required = false) Long tecnicoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataFim,
            @PageableDefault(size = 10, sort = "dataAbertura", direction = org.springframework.data.domain.Sort.Direction.DESC)
            Pageable pageable, @AuthenticationPrincipal Usuario operador) {
        return chamadoService.listar(status, prioridade, setorId, categoriaId, solicitanteId, tecnicoId,
                dataInicio, dataFim, pageable, operador);
    }

    @GetMapping("/chamados/{id}")
    public ChamadoDetalheRespostaDTO detalhar(@PathVariable Long id, @AuthenticationPrincipal Usuario operador) {
        return chamadoService.detalhar(id, operador);
    }

    @PatchMapping("/chamados/{id}/assumir")
    public ChamadoResponse assumir(@PathVariable Long id,
                                             @AuthenticationPrincipal Usuario operador) {
        return chamadoService.assumir(id, operador);
    }

    @PatchMapping("/chamados/{id}/resolver")
    public ChamadoResponse resolver(@PathVariable Long id,
                                              @Valid @RequestBody ResolverChamadoRequest entrada,
                                    @AuthenticationPrincipal Usuario operador) {
        return chamadoService.resolver(id, entrada, operador);
    }

    @PatchMapping("/chamados/{id}/cancelar")
    public ChamadoResponse cancelar(@PathVariable Long id,
                                              @AuthenticationPrincipal Usuario operador) {
        return chamadoService.cancelar(id, operador);
    }

    @PostMapping("/chamados/{id}/interacoes")
    public ResponseEntity<InteracaoResponse> registrarInteracao(@PathVariable Long id,
                                                                     @Valid @RequestBody InteracaoRequest entrada,
                                                                @AuthenticationPrincipal Usuario operador) {
        InteracaoResponse resposta = chamadoService.registrarInteracao(id, entrada, operador);
        return ResponseEntity.created(URI.create("/chamados/" + id + "/interacoes/" + resposta.id())).body(resposta);
    }

    @GetMapping("/usuarios/{id}/chamados")
    public PaginaRespostaDTO<ChamadoResponse> listarPorUsuario(
            @PathVariable Long id,
            @RequestParam(required = false) StatusChamado status,
            @PageableDefault(size = 10, sort = "dataAbertura", direction = org.springframework.data.domain.Sort.Direction.DESC)
            Pageable pageable, @AuthenticationPrincipal Usuario operador) {
        return chamadoService.listarPorUsuario(id, status, pageable, operador);
    }
}
