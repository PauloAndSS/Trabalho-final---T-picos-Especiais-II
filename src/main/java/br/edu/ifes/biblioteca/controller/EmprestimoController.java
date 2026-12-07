package br.edu.ifes.biblioteca.controller;

import br.edu.ifes.biblioteca.dto.EmprestimoRequest;
import br.edu.ifes.biblioteca.dto.EmprestimoResponse;
import br.edu.ifes.biblioteca.model.StatusEmprestimo;
import br.edu.ifes.biblioteca.service.EmprestimoService;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/emprestimos")
@RequiredArgsConstructor
public class EmprestimoController {

    private final EmprestimoService emprestimoService;

    @PostMapping
    public ResponseEntity<EmprestimoResponse> realizar(@Valid @RequestBody EmprestimoRequest request) {
        EmprestimoResponse emprestimo = emprestimoService.realizar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(emprestimo.id()).toUri();
        return ResponseEntity.created(location).body(emprestimo);
    }

    @GetMapping
    public PagedModel<EmprestimoResponse> listar(
            @RequestParam(required = false) Long leitorId,
            @RequestParam(required = false) StatusEmprestimo status,
            @PageableDefault(size = 10, sort = "dataEmprestimo", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(emprestimoService.listar(leitorId, status, pageable));
    }

    @GetMapping("/atrasados")
    public PagedModel<EmprestimoResponse> listarAtrasados(
            @PageableDefault(size = 10, sort = "dataPrevistaDevolucao") Pageable pageable) {
        return new PagedModel<>(emprestimoService.listarAtrasados(pageable));
    }

    @GetMapping("/{id}")
    public EmprestimoResponse buscarPorId(@PathVariable Long id) {
        return emprestimoService.buscarPorId(id);
    }

    @PostMapping("/{id}/devolucao")
    public EmprestimoResponse devolver(@PathVariable Long id) {
        return emprestimoService.devolver(id);
    }
}
