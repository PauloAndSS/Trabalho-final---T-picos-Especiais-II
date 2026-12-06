package br.edu.ifes.biblioteca.repository.memoria;

import br.edu.ifes.biblioteca.model.Livro;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class LivroRepositoryMemoria implements LivroRepository {

    private final Map<Long, Livro> livros = new ConcurrentHashMap<>();
    private final AtomicLong proximoId = new AtomicLong(1);

    @Override
    public List<Livro> findAll() {
        return livros.values().stream()
                .sorted(Comparator.comparing(Livro::getId))
                .toList();
    }

    @Override
    public Optional<Livro> findById(Long id) {
        return Optional.ofNullable(livros.get(id));
    }

    @Override
    public Livro save(Livro livro) {
        if (livro.getId() == null) {
            livro.setId(proximoId.getAndIncrement());
        }
        livros.put(livro.getId(), livro);
        return livro;
    }

    @Override
    public void deleteById(Long id) {
        livros.remove(id);
    }

    @Override
    public boolean existsByIsbn(String isbn) {
        return livros.values().stream()
                .anyMatch(livro -> livro.getIsbn().equals(isbn));
    }

    @Override
    public boolean existsByIsbnAndIdNot(String isbn, Long id) {
        return livros.values().stream()
                .anyMatch(livro -> livro.getIsbn().equals(isbn) && !livro.getId().equals(id));
    }
}
