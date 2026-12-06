package br.edu.ifes.biblioteca.dto;

import br.edu.ifes.biblioteca.model.Emprestimo;
import br.edu.ifes.biblioteca.model.StatusEmprestimo;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmprestimoResponse(
        Long id,
        Long livroId,
        String titulo,
        Long leitorId,
        String leitor,
        LocalDate dataEmprestimo,
        LocalDate dataPrevistaDevolucao,
        LocalDate dataDevolucao,
        BigDecimal multa,
        StatusEmprestimo status,
        boolean atrasado
) {

    public static EmprestimoResponse de(Emprestimo emprestimo, LocalDate hoje) {
        return new EmprestimoResponse(emprestimo.getId(),
                emprestimo.getLivro().getId(), emprestimo.getLivro().getTitulo(),
                emprestimo.getLeitor().getId(), emprestimo.getLeitor().getNome(),
                emprestimo.getDataEmprestimo(), emprestimo.getDataPrevistaDevolucao(),
                emprestimo.getDataDevolucao(), emprestimo.getMulta(), emprestimo.getStatus(),
                emprestimo.estaAtrasado(hoje));
    }
}
