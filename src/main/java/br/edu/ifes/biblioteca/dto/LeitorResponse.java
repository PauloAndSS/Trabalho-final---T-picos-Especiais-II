package br.edu.ifes.biblioteca.dto;

import br.edu.ifes.biblioteca.model.TipoLeitor;

public record LeitorResponse(
        Long id,
        String nome,
        String email,
        TipoLeitor tipo
) {
}
