package br.edu.ifes.biblioteca.repository;

import br.edu.ifes.biblioteca.model.Livro;
import java.util.List;
import java.util.Optional;

public interface LivroRepository {

    List<Livro> findAll();

    Optional<Livro> findById(Long id);

    Livro save(Livro livro);

    void deleteById(Long id);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);
}
