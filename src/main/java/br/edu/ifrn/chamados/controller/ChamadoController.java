package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.AssumirChamadoEntradaDTO;
import br.edu.ifrn.chamados.dto.CancelarChamadoEntradaDTO;
import br.edu.ifrn.chamados.dto.ChamadoAberturaEntradaDTO;
import br.edu.ifrn.chamados.dto.ChamadoDetalheRespostaDTO;
import br.edu.ifrn.chamados.dto.ChamadoResumoRespostaDTO;
import br.edu.ifrn.chamados.dto.InteracaoEntradaDTO;
import br.edu.ifrn.chamados.dto.InteracaoRespostaDTO;
import br.edu.ifrn.chamados.dto.PaginaRespostaDTO;
import br.edu.ifrn.chamados.dto.ResolverChamadoEntradaDTO;
import br.edu.ifrn.chamados.model.PrioridadeChamado;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.service.ChamadoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<ChamadoResumoRespostaDTO> abrir(@Valid @RequestBody ChamadoAberturaEntradaDTO entrada) {
        ChamadoResumoRespostaDTO resposta = chamadoService.abrir(entrada);
        return ResponseEntity.created(URI.create("/chamados/" + resposta.id())).body(resposta);
    }

    @GetMapping("/chamados")
    public PaginaRespostaDTO<ChamadoResumoRespostaDTO> listar(
            @RequestParam(required = false) StatusChamado status,
            @RequestParam(required = false) PrioridadeChamado prioridade,
            @RequestParam(required = false) Long setorId,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long solicitanteId,
            @RequestParam(required = false) Long tecnicoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataFim,
            @PageableDefault(size = 10, sort = "dataAbertura", direction = org.springframework.data.domain.Sort.Direction.DESC)
            Pageable pageable) {
        return chamadoService.listar(status, prioridade, setorId, categoriaId, solicitanteId, tecnicoId,
                dataInicio, dataFim, pageable);
    }

    @GetMapping("/chamados/{id}")
    public ChamadoDetalheRespostaDTO detalhar(@PathVariable Long id) {
        return chamadoService.detalhar(id);
    }

    @PatchMapping("/chamados/{id}/assumir")
    public ChamadoResumoRespostaDTO assumir(@PathVariable Long id,
                                             @Valid @RequestBody AssumirChamadoEntradaDTO entrada) {
        return chamadoService.assumir(id, entrada);
    }

    @PatchMapping("/chamados/{id}/resolver")
    public ChamadoResumoRespostaDTO resolver(@PathVariable Long id,
                                              @Valid @RequestBody ResolverChamadoEntradaDTO entrada) {
        return chamadoService.resolver(id, entrada);
    }

    @PatchMapping("/chamados/{id}/cancelar")
    public ChamadoResumoRespostaDTO cancelar(@PathVariable Long id,
                                              @Valid @RequestBody CancelarChamadoEntradaDTO entrada) {
        return chamadoService.cancelar(id, entrada);
    }

    @PostMapping("/chamados/{id}/interacoes")
    public ResponseEntity<InteracaoRespostaDTO> registrarInteracao(@PathVariable Long id,
                                                                     @Valid @RequestBody InteracaoEntradaDTO entrada) {
        InteracaoRespostaDTO resposta = chamadoService.registrarInteracao(id, entrada);
        return ResponseEntity.created(URI.create("/chamados/" + id + "/interacoes/" + resposta.id())).body(resposta);
    }

    @GetMapping("/usuarios/{id}/chamados")
    public PaginaRespostaDTO<ChamadoResumoRespostaDTO> listarPorUsuario(
            @PathVariable Long id,
            @RequestParam(required = false) StatusChamado status,
            @PageableDefault(size = 10, sort = "dataAbertura", direction = org.springframework.data.domain.Sort.Direction.DESC)
            Pageable pageable) {
        return chamadoService.listarPorUsuario(id, status, pageable);
    }
}
