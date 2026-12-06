package br.edu.ifes.biblioteca.repository.memoria;

import br.edu.ifes.biblioteca.model.Emprestimo;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class EmprestimoRepositoryMemoria implements EmprestimoRepository {

    private final Map<Long, Emprestimo> emprestimos = new ConcurrentHashMap<>();
    private final AtomicLong proximoId = new AtomicLong(1);

    @Override
    public List<Emprestimo> findAll() {
        return emprestimos.values().stream()
                .sorted(Comparator.comparing(Emprestimo::getId))
                .toList();
    }

    @Override
    public Optional<Emprestimo> findById(Long id) {
        return Optional.ofNullable(emprestimos.get(id));
    }

    @Override
    public Emprestimo save(Emprestimo emprestimo) {
        if (emprestimo.getId() == null) {
            emprestimo.setId(proximoId.getAndIncrement());
        }
        emprestimos.put(emprestimo.getId(), emprestimo);
        return emprestimo;
    }

    @Override
    public long countByLivroIdAndDataDevolucaoIsNull(Long livroId) {
        return emprestimos.values().stream()
                .filter(emprestimo -> emprestimo.getLivroId().equals(livroId))
                .filter(Emprestimo::estaAtivo)
                .count();
    }

    @Override
    public boolean existsByLivroIdAndDataDevolucaoIsNull(Long livroId) {
        return emprestimos.values().stream()
                .anyMatch(emprestimo -> emprestimo.getLivroId().equals(livroId) && emprestimo.estaAtivo());
    }

    @Override
    public boolean existsByLeitorIdAndDataDevolucaoIsNull(Long leitorId) {
        return emprestimos.values().stream()
                .anyMatch(emprestimo -> emprestimo.getLeitorId().equals(leitorId) && emprestimo.estaAtivo());
    }
}
