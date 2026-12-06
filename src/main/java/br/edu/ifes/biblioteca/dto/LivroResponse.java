package br.edu.ifes.biblioteca.dto;

import br.edu.ifes.biblioteca.model.Livro;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Detalhe de um livro, com a categoria e os autores completos. */
public record LivroResponse(
        Long id,
        String titulo,
        String isbn,
        Integer anoPublicacao,
        Integer quantidadeTotal,
        Integer quantidadeDisponivel,
        CategoriaResponse categoria,
        List<AutorResponse> autores,
        LocalDateTime criadoEm
) {

    public static LivroResponse de(Livro livro) {
        List<AutorResponse> autores = livro.getAutores().stream()
                .map(AutorResponse::de)
                .sorted(Comparator.comparing(AutorResponse::nome))
                .toList();
        return new LivroResponse(livro.getId(), livro.getTitulo(), livro.getIsbn(), livro.getAnoPublicacao(),
                livro.getQuantidadeTotal(), livro.getQuantidadeDisponivel(),
                CategoriaResponse.de(livro.getCategoria()), autores, livro.getCriadoEm());
    }
}
