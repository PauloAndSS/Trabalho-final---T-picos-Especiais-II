package br.edu.ifes.biblioteca.strategy;

import br.edu.ifes.biblioteca.model.TipoLeitor;
import java.math.BigDecimal;

public interface PoliticaEmprestimo {

    TipoLeitor tipo();

    int prazoEmDias();

    int limiteEmprestimos();

    BigDecimal calcularMulta(long diasAtraso);
}
