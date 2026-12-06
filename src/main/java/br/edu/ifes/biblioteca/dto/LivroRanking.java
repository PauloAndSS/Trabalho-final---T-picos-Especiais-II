package br.edu.ifes.biblioteca.dto;

/** Projeção do relatório de livros mais emprestados (montada direto pela JPQL). */
public record LivroRanking(Long livroId, String titulo, Long totalEmprestimos) {
}
