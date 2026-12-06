package br.edu.ifes.biblioteca.repository;

import br.edu.ifes.biblioteca.model.Emprestimo;
import java.util.List;
import java.util.Optional;

public interface EmprestimoRepository {

    List<Emprestimo> findAll();

    Optional<Emprestimo> findById(Long id);

    Emprestimo save(Emprestimo emprestimo);

    long countByLivroIdAndDataDevolucaoIsNull(Long livroId);

    boolean existsByLivroIdAndDataDevolucaoIsNull(Long livroId);

    boolean existsByLeitorIdAndDataDevolucaoIsNull(Long leitorId);
}
