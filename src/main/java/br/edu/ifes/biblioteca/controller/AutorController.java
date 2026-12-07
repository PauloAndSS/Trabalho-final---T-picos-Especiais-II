package br.edu.ifes.biblioteca.controller;

import br.edu.ifes.biblioteca.dto.AutorRequest;
import br.edu.ifes.biblioteca.dto.AutorResponse;
import br.edu.ifes.biblioteca.service.AutorService;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/autores")
@RequiredArgsConstructor
public class AutorController {

    private final AutorService autorService;

    @PostMapping
    public ResponseEntity<AutorResponse> cadastrar(@Valid @RequestBody AutorRequest request) {
        AutorResponse autor = autorService.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(autor.id()).toUri();
        return ResponseEntity.created(location).body(autor);
    }

    @GetMapping
    public PagedModel<AutorResponse> listar(@RequestParam(required = false) String nome,
                                            @PageableDefault(size = 10, sort = "nome") Pageable pageable) {
        return new PagedModel<>(autorService.listar(nome, pageable));
    }
}
