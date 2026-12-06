package br.edu.ifes.biblioteca.repository;

import br.edu.ifes.biblioteca.model.Leitor;
import java.util.List;
import java.util.Optional;

public interface LeitorRepository {

    List<Leitor> findAll();

    Optional<Leitor> findById(Long id);

    Leitor save(Leitor leitor);

    void deleteById(Long id);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
