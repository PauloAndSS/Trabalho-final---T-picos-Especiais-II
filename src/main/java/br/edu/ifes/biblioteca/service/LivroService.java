package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.LivroRequest;
import br.edu.ifes.biblioteca.dto.LivroResponse;
import br.edu.ifes.biblioteca.exception.RecursoNaoEncontradoException;
import br.edu.ifes.biblioteca.exception.RegraNegocioException;
import br.edu.ifes.biblioteca.model.Livro;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LivroService {

    private final LivroRepository livroRepository;
    private final EmprestimoRepository emprestimoRepository;

    public LivroResponse cadastrar(LivroRequest request) {
        if (livroRepository.existsByIsbn(request.isbn())) {
            throw new RegraNegocioException("Já existe um livro com o ISBN " + request.isbn());
        }
        Livro livro = new Livro(null, request.titulo(), request.autor(), request.isbn(),
                request.anoPublicacao(), request.quantidadeTotal());
        return toResponse(livroRepository.save(livro));
    }

    public List<LivroResponse> listar(String autor, Boolean disponivel) {
        return livroRepository.findAll().stream()
                .filter(livro -> autor == null || livro.getAutor().toLowerCase().contains(autor.toLowerCase()))
                .map(this::toResponse)
                .filter(livro -> disponivel == null || (livro.quantidadeDisponivel() > 0) == disponivel)
                .toList();
    }

    public LivroResponse buscarPorId(Long id) {
        return toResponse(buscarLivro(id));
    }

    public LivroResponse atualizar(Long id, LivroRequest request) {
        Livro livro = buscarLivro(id);
        if (livroRepository.existsByIsbnAndIdNot(request.isbn(), id)) {
            throw new RegraNegocioException("Já existe um livro com o ISBN " + request.isbn());
        }
        livro.setTitulo(request.titulo());
        livro.setAutor(request.autor());
        livro.setIsbn(request.isbn());
        livro.setAnoPublicacao(request.anoPublicacao());
        livro.setQuantidadeTotal(request.quantidadeTotal());
        return toResponse(livroRepository.save(livro));
    }

    public void remover(Long id) {
        buscarLivro(id);
        if (emprestimoRepository.existsByLivroIdAndDataDevolucaoIsNull(id)) {
            throw new RegraNegocioException("O livro possui empréstimo ativo e não pode ser removido");
        }
        livroRepository.deleteById(id);
    }

    private Livro buscarLivro(Long id) {
        return livroRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro " + id + " não encontrado"));
    }

    private LivroResponse toResponse(Livro livro) {
        long emprestados = emprestimoRepository.countByLivroIdAndDataDevolucaoIsNull(livro.getId());
        int disponivel = livro.getQuantidadeTotal() - (int) emprestados;
        return new LivroResponse(livro.getId(), livro.getTitulo(), livro.getAutor(), livro.getIsbn(),
                livro.getAnoPublicacao(), livro.getQuantidadeTotal(), disponivel);
    }
}
