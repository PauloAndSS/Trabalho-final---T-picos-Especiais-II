package br.edu.ifes.biblioteca.repository.spec;

import br.edu.ifes.biblioteca.model.Emprestimo;
import br.edu.ifes.biblioteca.model.StatusEmprestimo;
import org.springframework.data.jpa.domain.Specification;

public final class EmprestimoSpecs {

    private EmprestimoSpecs() {
    }

    public static Specification<Emprestimo> leitorIgual(Long leitorId) {
        return (raiz, consulta, cb) -> leitorId == null ? null : cb.equal(raiz.get("leitor").get("id"), leitorId);
    }

    public static Specification<Emprestimo> statusIgual(StatusEmprestimo status) {
        return (raiz, consulta, cb) -> status == null ? null : cb.equal(raiz.get("status"), status);
    }
}
