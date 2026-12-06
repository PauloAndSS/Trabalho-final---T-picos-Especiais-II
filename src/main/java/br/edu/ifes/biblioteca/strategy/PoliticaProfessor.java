package br.edu.ifes.biblioteca.strategy;

import br.edu.ifes.biblioteca.model.TipoLeitor;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PoliticaProfessor implements PoliticaEmprestimo {

    private final int prazoEmDias;
    private final int limiteEmprestimos;
    private final BigDecimal multaDiaria;

    public PoliticaProfessor(@Value("${biblioteca.professor.prazo-dias}") int prazoEmDias,
                             @Value("${biblioteca.professor.limite-emprestimos}") int limiteEmprestimos,
                             @Value("${biblioteca.professor.multa-diaria}") BigDecimal multaDiaria) {
        this.prazoEmDias = prazoEmDias;
        this.limiteEmprestimos = limiteEmprestimos;
        this.multaDiaria = multaDiaria;
    }

    @Override
    public TipoLeitor tipo() {
        return TipoLeitor.PROFESSOR;
    }

    @Override
    public int prazoEmDias() {
        return prazoEmDias;
    }

    @Override
    public int limiteEmprestimos() {
        return limiteEmprestimos;
    }

    @Override
    public BigDecimal calcularMulta(long diasAtraso) {
        return multaDiaria.multiply(BigDecimal.valueOf(diasAtraso)).setScale(2, RoundingMode.HALF_UP);
    }
}
