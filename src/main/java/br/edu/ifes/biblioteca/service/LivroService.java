package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.LivroRequest;
import br.edu.ifes.biblioteca.dto.LivroResponse;
import br.edu.ifes.biblioteca.dto.LivroResumoResponse;
import br.edu.ifes.biblioteca.exception.RecursoNaoEncontradoException;
import br.edu.ifes.biblioteca.exception.RegraNegocioException;
import br.edu.ifes.biblioteca.model.Autor;
import br.edu.ifes.biblioteca.model.Categoria;
import br.edu.ifes.biblioteca.model.Livro;
import br.edu.ifes.biblioteca.model.StatusEmprestimo;
import br.edu.ifes.biblioteca.repository.AutorRepository;
import br.edu.ifes.biblioteca.repository.CategoriaRepository;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import br.edu.ifes.biblioteca.repository.spec.LivroSpecs;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LivroService {

    private final LivroRepository livroRepository;
    private final CategoriaRepository categoriaRepository;
    private final AutorRepository autorRepository;
    private final EmprestimoRepository emprestimoRepository;

    @Transactional
    public LivroResponse cadastrar(LivroRequest request) {
        if (livroRepository.existsByIsbn(request.isbn())) {
            throw new RegraNegocioException("Já existe um livro com o ISBN " + request.isbn());
        }
        Livro livro = new Livro();
        preencher(livro, request);
        livro.setQuantidadeTotal(request.quantidadeTotal());
        livro.setQuantidadeDisponivel(request.quantidadeTotal());
        return LivroResponse.de(livroRepository.save(livro));
    }

    public Page<LivroResumoResponse> buscar(String titulo, String autor, Long categoriaId, Boolean disponivel,
                                            Pageable pageable) {
        Specification<Livro> filtro = Specification.allOf(
                LivroSpecs.tituloContem(titulo),
                LivroSpecs.autorContem(autor),
                LivroSpecs.categoriaIgual(categoriaId),
                LivroSpecs.disponivel(disponivel));
        return livroRepository.findAll(filtro, pageable).map(LivroResumoResponse::de);
    }

    public LivroResponse buscarPorId(Long id) {
        return LivroResponse.de(buscarLivro(id));
    }

    @Transactional
    public LivroResponse atualizar(Long id, LivroRequest request) {
        Livro livro = buscarLivro(id);
        if (livroRepository.existsByIsbnAndIdNot(request.isbn(), id)) {
            throw new RegraNegocioException("Já existe um livro com o ISBN " + request.isbn());
        }
        int emprestados = livro.quantidadeEmprestada();
        if (request.quantidadeTotal() < emprestados) {
            throw new RegraNegocioException("A quantidade total não pode ser menor que os " + emprestados
                    + " exemplares emprestados no momento");
        }
        preencher(livro, request);
        livro.setQuantidadeTotal(request.quantidadeTotal());
        livro.setQuantidadeDisponivel(request.quantidadeTotal() - emprestados);
        // dirty checking: a entidade gerenciada é atualizada no commit, sem save()
        return LivroResponse.de(livro);
    }

    @Transactional
    public void remover(Long id) {
        Livro livro = livroRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro " + id + " não encontrado"));
        if (emprestimoRepository.existsByLivroIdAndStatus(id, StatusEmprestimo.ATIVO)) {
            throw new RegraNegocioException("O livro possui empréstimo ativo e não pode ser removido");
        }
        livroRepository.delete(livro);
        // força o DELETE agora: se houver histórico de empréstimos, a FK do banco
        // recusa e o erro de integridade é tratado pelo advice como 409
        livroRepository.flush();
    }

    private void preencher(Livro livro, LivroRequest request) {
        livro.setTitulo(request.titulo().trim());
        livro.setIsbn(request.isbn());
        livro.setAnoPublicacao(request.anoPublicacao());
        livro.setCategoria(buscarCategoria(request.categoriaId()));
        livro.getAutores().clear();
        livro.getAutores().addAll(buscarAutores(request.autoresIds()));
    }

    private Livro buscarLivro(Long id) {
        return livroRepository.findDetalhadoById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro " + id + " não encontrado"));
    }

    private Categoria buscarCategoria(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria " + id + " não encontrada"));
    }

    /** RN12: todos os autores informados precisam existir. */
    private Set<Autor> buscarAutores(List<Long> ids) {
        Set<Long> distintos = new LinkedHashSet<>(ids);
        List<Autor> encontrados = autorRepository.findAllById(distintos);
        if (encontrados.size() != distintos.size()) {
            Set<Long> achados = encontrados.stream().map(Autor::getId).collect(Collectors.toSet());
            String faltando = distintos.stream().filter(idAutor -> !achados.contains(idAutor))
                    .map(String::valueOf).collect(Collectors.joining(", "));
            throw new RecursoNaoEncontradoException("Autor(es) não encontrado(s): " + faltando);
        }
        return new LinkedHashSet<>(encontrados);
    }
}
