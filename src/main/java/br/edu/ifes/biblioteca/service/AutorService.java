package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.AutorRequest;
import br.edu.ifes.biblioteca.dto.AutorResponse;
import br.edu.ifes.biblioteca.model.Autor;
import br.edu.ifes.biblioteca.repository.AutorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AutorService {

    private final AutorRepository autorRepository;

    @Transactional
    public AutorResponse cadastrar(AutorRequest request) {
        Autor autor = autorRepository.save(new Autor(request.nome().trim(), request.nacionalidade()));
        return AutorResponse.de(autor);
    }

    public Page<AutorResponse> listar(String nome, Pageable pageable) {
        Page<Autor> autores = nome == null || nome.isBlank()
                ? autorRepository.findAll(pageable)
                : autorRepository.findByNomeContainingIgnoreCase(nome.trim(), pageable);
        return autores.map(AutorResponse::de);
    }
}
