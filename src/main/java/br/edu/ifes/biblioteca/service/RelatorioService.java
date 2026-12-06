package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.LivroRanking;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RelatorioService {

    private final EmprestimoRepository emprestimoRepository;

    public List<LivroRanking> livrosMaisEmprestados(int limite) {
        return emprestimoRepository.buscarMaisEmprestados(PageRequest.of(0, limite));
    }
}
