package br.edu.ifes.biblioteca.controller;

import br.edu.ifes.biblioteca.dto.LivroRequest;
import br.edu.ifes.biblioteca.dto.LivroResponse;
import br.edu.ifes.biblioteca.dto.LivroResumoResponse;
import br.edu.ifes.biblioteca.service.LivroService;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/livros")
@RequiredArgsConstructor
public class LivroController {

    private final LivroService livroService;

    @PostMapping
    public ResponseEntity<LivroResponse> cadastrar(@Valid @RequestBody LivroRequest request) {
        LivroResponse livro = livroService.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(livro.id()).toUri();
        return ResponseEntity.created(location).body(livro);
    }

    @GetMapping
    public PagedModel<LivroResumoResponse> listar(@RequestParam(required = false) String titulo,
                                                  @RequestParam(required = false) String autor,
                                                  @RequestParam(required = false) Long categoriaId,
                                                  @RequestParam(required = false) Boolean disponivel,
                                                  @PageableDefault(size = 10, sort = "titulo") Pageable pageable) {
        return new PagedModel<>(livroService.buscar(titulo, autor, categoriaId, disponivel, pageable));
    }

    @GetMapping("/{id}")
    public LivroResponse buscarPorId(@PathVariable Long id) {
        return livroService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    public LivroResponse atualizar(@PathVariable Long id, @Valid @RequestBody LivroRequest request) {
        return livroService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        livroService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
