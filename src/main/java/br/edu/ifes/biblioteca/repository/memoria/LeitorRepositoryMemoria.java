package br.edu.ifes.biblioteca.repository.memoria;

import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.repository.LeitorRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class LeitorRepositoryMemoria implements LeitorRepository {

    private final Map<Long, Leitor> leitores = new ConcurrentHashMap<>();
    private final AtomicLong proximoId = new AtomicLong(1);

    @Override
    public List<Leitor> findAll() {
        return leitores.values().stream()
                .sorted(Comparator.comparing(Leitor::getId))
                .toList();
    }

    @Override
    public Optional<Leitor> findById(Long id) {
        return Optional.ofNullable(leitores.get(id));
    }

    @Override
    public Leitor save(Leitor leitor) {
        if (leitor.getId() == null) {
            leitor.setId(proximoId.getAndIncrement());
        }
        leitores.put(leitor.getId(), leitor);
        return leitor;
    }

    @Override
    public void deleteById(Long id) {
        leitores.remove(id);
    }

    @Override
    public boolean existsByEmail(String email) {
        return leitores.values().stream()
                .anyMatch(leitor -> leitor.getEmail().equalsIgnoreCase(email));
    }

    @Override
    public boolean existsByEmailAndIdNot(String email, Long id) {
        return leitores.values().stream()
                .anyMatch(leitor -> leitor.getEmail().equalsIgnoreCase(email) && !leitor.getId().equals(id));
    }
}
