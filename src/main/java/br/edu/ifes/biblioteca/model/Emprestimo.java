package br.edu.ifes.biblioteca.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class Emprestimo {

    private Long id;
    private Long livroId;
    private Long leitorId;
    private LocalDate dataEmprestimo;
    private LocalDate dataPrevistaDevolucao;
    private LocalDate dataDevolucao;
    private BigDecimal multa;

    public boolean estaAtivo() {
        return dataDevolucao == null;
    }

    public boolean estaAtrasado(LocalDate hoje) {
        return estaAtivo() && dataPrevistaDevolucao.isBefore(hoje);
    }
}
