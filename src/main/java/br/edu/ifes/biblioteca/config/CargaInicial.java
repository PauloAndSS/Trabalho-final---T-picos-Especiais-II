package br.edu.ifes.biblioteca.config;

import br.edu.ifes.biblioteca.model.Emprestimo;
import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.model.Livro;
import br.edu.ifes.biblioteca.model.TipoLeitor;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import br.edu.ifes.biblioteca.repository.LeitorRepository;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CargaInicial {

    private final LivroRepository livroRepository;
    private final LeitorRepository leitorRepository;
    private final EmprestimoRepository emprestimoRepository;
    private final Clock clock;

    @PostConstruct
    public void carregarDados() {
        Livro codigoLimpo = livroRepository.save(new Livro(null, "Código Limpo", "Robert C. Martin", "9788575228775", 2009, 2));
        livroRepository.save(new Livro(null, "O Programador Pragmático", "Andrew Hunt e David Thomas", "9788575222908", 2010, 1));
        livroRepository.save(new Livro(null, "Engenharia de Software", "Ian Sommerville", "9788543102093", 2019, 3));

        Leitor ana = leitorRepository.save(new Leitor(null, "Ana Souza", "ana.souza@campus.edu.br", TipoLeitor.ALUNO));
        leitorRepository.save(new Leitor(null, "Carlos Lima", "carlos.lima@campus.edu.br", TipoLeitor.PROFESSOR));

        LocalDate hoje = LocalDate.now(clock);
        emprestimoRepository.save(new Emprestimo(null, codigoLimpo.getId(), ana.getId(),
                hoje.minusDays(15), hoje.minusDays(8), null, new BigDecimal("0.00")));
    }
}
