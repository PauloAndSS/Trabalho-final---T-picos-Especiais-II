package br.edu.ifes.biblioteca.repository.spec;

import br.edu.ifes.biblioteca.model.Autor;
import br.edu.ifes.biblioteca.model.Livro;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

/**
 * Critérios opcionais da busca de livros. Cada método devolve um critério,
 * ou null quando o filtro não veio — e então ele não entra na consulta.
 */
public final class LivroSpecs {

    private LivroSpecs() {
    }

    public static Specification<Livro> tituloContem(String titulo) {
        return (raiz, consulta, cb) -> estaVazio(titulo)
                ? null
                : cb.like(cb.lower(raiz.get("titulo")), "%" + titulo.trim().toLowerCase() + "%");
    }

    /** Usa EXISTS em vez de JOIN para não duplicar livros com vários autores na página. */
    public static Specification<Livro> autorContem(String autor) {
        return (raiz, consulta, cb) -> {
            if (estaVazio(autor)) {
                return null;
            }
            Subquery<Long> sub = consulta.subquery(Long.class);
            Root<Livro> livro = sub.from(Livro.class);
            Join<Livro, Autor> autores = livro.join("autores");
            sub.select(livro.get("id"))
                    .where(cb.equal(livro.get("id"), raiz.get("id")),
                            cb.like(cb.lower(autores.get("nome")), "%" + autor.trim().toLowerCase() + "%"));
            return cb.exists(sub);
        };
    }

    public static Specification<Livro> categoriaIgual(Long categoriaId) {
        return (raiz, consulta, cb) -> categoriaId == null
                ? null
                : cb.equal(raiz.get("categoria").get("id"), categoriaId);
    }

    public static Specification<Livro> disponivel(Boolean disponivel) {
        if (disponivel == null) {
            return (raiz, consulta, cb) -> null;
        }
        return (raiz, consulta, cb) -> disponivel
                ? cb.greaterThan(raiz.get("quantidadeDisponivel"), 0)
                : cb.equal(raiz.get("quantidadeDisponivel"), 0);
    }

    private static boolean estaVazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
