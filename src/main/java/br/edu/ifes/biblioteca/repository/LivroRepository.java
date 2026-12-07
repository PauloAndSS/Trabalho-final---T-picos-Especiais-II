package br.edu.ifes.biblioteca.repository;

import br.edu.ifes.biblioteca.model.Livro;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LivroRepository extends JpaRepository<Livro, Long>, JpaSpecificationExecutor<Livro> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    boolean existsByCategoriaId(Long categoriaId);

    /**
     * Listagem com filtros dinâmicos. A categoria (ManyToOne) vem no mesmo SELECT;
     * os autores (coleção) são carregados em lote (default_batch_fetch_size), pois
     * JOIN FETCH de coleção com paginação faria o Hibernate paginar em memória.
     */
    @Override
    @EntityGraph(attributePaths = "categoria")
    Page<Livro> findAll(Specification<Livro> spec, Pageable pageable);

    /** Busca um livro já com categoria e autores (sem coleção paginada, então pode buscar tudo). */
    @EntityGraph(attributePaths = {"categoria", "autores"})
    Optional<Livro> findDetalhadoById(Long id);
}
