package br.edu.ifes.biblioteca.repository.spec;

import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.model.TipoLeitor;
import org.springframework.data.jpa.domain.Specification;

public final class LeitorSpecs {

    private LeitorSpecs() {
    }

    public static Specification<Leitor> nomeContem(String nome) {
        return (raiz, consulta, cb) -> nome == null || nome.isBlank()
                ? null
                : cb.like(cb.lower(raiz.get("nome")), "%" + nome.trim().toLowerCase() + "%");
    }

    public static Specification<Leitor> tipoIgual(TipoLeitor tipo) {
        return (raiz, consulta, cb) -> tipo == null ? null : cb.equal(raiz.get("tipo"), tipo);
    }
}
