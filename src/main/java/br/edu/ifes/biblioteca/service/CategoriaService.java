package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.CategoriaRequest;
import br.edu.ifes.biblioteca.dto.CategoriaResponse;
import br.edu.ifes.biblioteca.exception.RecursoNaoEncontradoException;
import br.edu.ifes.biblioteca.exception.RegraNegocioException;
import br.edu.ifes.biblioteca.model.Categoria;
import br.edu.ifes.biblioteca.repository.CategoriaRepository;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final LivroRepository livroRepository;

    @Transactional
    public CategoriaResponse cadastrar(CategoriaRequest request) {
        if (categoriaRepository.existsByNomeIgnoreCase(request.nome())) {
            throw new RegraNegocioException("Já existe uma categoria com o nome " + request.nome());
        }
        Categoria categoria = categoriaRepository.save(new Categoria(request.nome().trim(), request.descricao()));
        return CategoriaResponse.de(categoria);
    }

    public Page<CategoriaResponse> listar(Pageable pageable) {
        return categoriaRepository.findAll(pageable).map(CategoriaResponse::de);
    }

    @Transactional
    public void remover(Long id) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria " + id + " não encontrada"));
        if (livroRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException("A categoria " + categoria.getNome()
                    + " possui livros e não pode ser removida");
        }
        categoriaRepository.delete(categoria);
    }
}
