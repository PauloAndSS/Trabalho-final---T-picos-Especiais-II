package br.edu.ifes.biblioteca.repository;

import br.edu.ifes.biblioteca.dto.LivroRanking;
import br.edu.ifes.biblioteca.model.Emprestimo;
import br.edu.ifes.biblioteca.model.StatusEmprestimo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long>, JpaSpecificationExecutor<Emprestimo> {

    /** Listagem sem N+1: livro e leitor vêm no mesmo SELECT (LEFT JOIN). */
    @Override
    @EntityGraph(attributePaths = {"livro", "leitor"})
    Page<Emprestimo> findAll(Specification<Emprestimo> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    Page<Emprestimo> findByStatusAndDataPrevistaDevolucaoBefore(StatusEmprestimo status, LocalDate data,
                                                                Pageable pageable);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    Optional<Emprestimo> findDetalhadoById(Long id);

    long countByLeitorIdAndStatus(Long leitorId, StatusEmprestimo status);

    boolean existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(Long leitorId, StatusEmprestimo status,
                                                                     LocalDate data);

    boolean existsByLivroIdAndStatus(Long livroId, StatusEmprestimo status);

    boolean existsByLeitorIdAndStatus(Long leitorId, StatusEmprestimo status);

    /** Relatório: JPQL com GROUP BY e projeção direta para o DTO. */
    @Query("""
            select new br.edu.ifes.biblioteca.dto.LivroRanking(l.id, l.titulo, count(e))
            from Emprestimo e join e.livro l
            group by l.id, l.titulo
            order by count(e) desc, l.titulo asc
            """)
    List<LivroRanking> buscarMaisEmprestados(Pageable limite);
}
